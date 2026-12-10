# Sequence Diagram

## 1. Transferência entre Contas (Obrigatório)

**Onde está:** `TransactionController.transferFund` → `TransactionService.transferFund`

**Por que escolher:** É o fluxo principal de negócio e mostra decisões técnicas importantes (evitar deadlock e race condition).

### Participantes

| Participante | Papel |
|---|---|
| Cliente | Usuário autenticado que solicita a transferência |
| TransactionController | Recebe a requisição, valida o DTO e extrai o `userId` do token |
| TransactionService | Orquestra o fluxo dentro de uma transação (`@Transactional`) |
| AccountRepository | Resolve IDs e aplica o lock pessimista nas contas |
| Account (origem) | Entidade de domínio que executa `debit` |
| Account (destino) | Entidade de domínio que executa `credit` |
| TransactionRepository | Persiste o registro da transação |

### Pontos-chave do fluxo

- Resolução de `sourceId` (por `accountId` + `userId`) e `destinationId` (por `accountNumber`).
- Validação de mesma conta (`SameAccountTransferException`).
- Lock pessimista ordenado por ID em `AccountRepository.findAllByIdForUpdate` (`PESSIMISTIC_WRITE` + `order by a.id`).
- Checagem de status `ACTIVE` em ambas as contas.
- Chamada de domínio `Account.debit` (com `InsufficientBalanceException`) e `Account.credit`.
- Gravação do registro `Transaction` (`TRANSFER` / `COMPLETED`).

### Diagrama

```mermaid
sequenceDiagram
    autonumber
    actor Cliente
    participant TC as TransactionController
    participant TS as TransactionService
    participant AR as AccountRepository
    participant AO as Account (origem)
    participant AD as Account (destino)
    participant TR as TransactionRepository

    Cliente->>TC: POST /transfer/{accountId}<br/>(toAccountNumber, amount, description)
    Note over TC: @Valid TransferFundRequestDTO<br/>+ @AuthenticationPrincipal (userId)
    TC->>TS: transferFund(accountId, requestDTO, userId)

    activate TS
    Note over TS: @Transactional (início)

    TS->>AR: findIdByIdAndUserId(accountId, userId)
    AR-->>TS: sourceId
    alt conta de origem não encontrada
        TS-->>TC: ResourceNotFoundException (404)
        TC-->>Cliente: 404 Account not found
    end

    TS->>AR: findIdByAccountNumber(toAccountNumber)
    AR-->>TS: destinationId
    alt conta de destino não encontrada
        TS-->>TC: ResourceNotFoundException (404)
        TC-->>Cliente: 404 Destination account unavailable
    end

    alt sourceId == destinationId
        TS-->>TC: SameAccountTransferException (422)
        TC-->>Cliente: 422 SAME_ACCOUNT_TRANSFER
    end

    TS->>AR: findAllByIdForUpdate([sourceId, destinationId])
    Note over AR: PESSIMISTIC_WRITE<br/>ORDER BY a.id<br/>(evita deadlock e race condition)
    AR-->>TS: Lista de Account (travadas)
    Note over TS: Monta Map por ID<br/>source = map[sourceId]<br/>destination = map[destinationId]

    alt source == null ou destination == null
        TS-->>TC: ResourceNotFoundException (404)
        TC-->>Cliente: 404 Account not found
    end

    alt status != ACTIVE em alguma das contas
        TS-->>TC: ResourceNotFoundException (404)
        TC-->>Cliente: 404 Destination account unavailable
    end

    TS->>AO: debit(amount)
    alt saldo insuficiente
        AO-->>TS: InsufficientBalanceException
        TS-->>TC: InsufficientBalanceException
        TC-->>Cliente: Erro de saldo insuficiente
    else saldo suficiente
        AO-->>TS: saldo atualizado
    end

    TS->>AD: credit(amount)
    AD-->>TS: saldo atualizado

    TS->>TR: save(Transaction<br/>TRANSFER / COMPLETED)
    TR-->>TS: Transaction persistida

    Note over TS: @Transactional (commit)<br/>flush dos saldos + libera locks
    TS-->>TC: TransactionResponseDTO.from(transaction)
    deactivate TS
    TC-->>Cliente: 201 Created (TransactionResponseDTO)
```

### Cenários de erro

| Situação | Exceção | HTTP |
|---|---|---|
| Conta de origem não pertence ao usuário ou não existe | `ResourceNotFoundException` ("Account not found.") | 404 |
| Conta de destino não existe | `ResourceNotFoundException` ("Destination account unavailable.") | 404 |
| Origem e destino são a mesma conta | `SameAccountTransferException` (`SAME_ACCOUNT_TRANSFER`) | 422 |
| Alguma conta não retornou do lock | `ResourceNotFoundException` ("Account not found.") | 404 |
| Origem ou destino com status diferente de `ACTIVE` | `ResourceNotFoundException` ("Destination account unavailable.") | 404 |
| Saldo da origem menor que o valor | `InsufficientBalanceException` | conforme `BusinessException` |
| Payload inválido (`toAccountNumber` em branco, `amount` < 0.01 ou nulo, `description` > 255) | `MethodArgumentNotValidException` | 400 |

### Decisões técnicas

- **Lock pessimista ordenado:** `findAllByIdForUpdate` usa `PESSIMISTIC_WRITE` com `order by a.id`. Assim, transferências cruzadas simultâneas (A→B e B→A) adquirem os locks sempre na mesma ordem, o que evita **deadlock**. O lock também impede **race condition** sobre o saldo (lost update).
- **Resolução de IDs antes do lock:** `sourceId` e `destinationId` são obtidos com queries leves (apenas o ID). O lock só é aplicado depois da validação de mesma conta, evitando travar linhas desnecessariamente.
- **Autorização na origem:** `findIdByIdAndUserId` garante que a conta de origem pertence ao usuário autenticado.
- **Regras no domínio:** `Account.debit` valida o saldo e `Account.credit` apenas soma, mantendo a regra de negócio dentro da entidade.
- **Persistência via dirty checking:** não há `save` explícito nas contas. As alterações de saldo são gravadas no commit pelo JPA, pois as entidades estão gerenciadas.
- **Atomicidade:** `@Transactional` garante que débito, crédito e registro da `Transaction` sejam confirmados juntos. Qualquer exceção causa rollback e libera os locks.
- **Controle otimista complementar:** `Account` possui `@Version`, como uma segunda camada de proteção contra escrita concorrente.

================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================================

2. Login com Controle de Bloqueio (Segurança / Autenticação)

  • Onde está: AuthController.login → AuthService.login
  • Por que escolher: Tem várias ramificações (alt) ricas e mostra o controle de tentativas falhas com noRollbackFor.
  • Participantes sugeridos: Cliente → AuthController → AuthService → UserRepository → SecurityStateRepository (UserSecurityState) → PasswordEncoder → JwtService
  • Pontos-chave do fluxo:
      • Busca por CPF (rejeita com InvalidCredentialsException se não existir para evitar enumeração).
      • Busca ou criação de UserSecurityState, checagem de bloqueio ativo (isLocked()) e desbloqueio automático se expirado (hasExpiredLock()).
      • Validação de senha + status ACTIVE: em caso de falha, incrementa tentativas e bloqueia por 15 minutos ao atingir 5 falhas consecutivas (persistindo mesmo com exceção por causa do noRollbackFor).
      • Em caso de sucesso, reseta falhas e gera accessToken e refreshToken via JwtService.

3. Encerramento de Conta em Duas Etapas (Fluxo Multi-etapa + Lock + E-mail)

  • Onde está: AccountController.closeAccountRequest / closeAccountConfirm → AccountService
  • Por que escolher: É um dos fluxos mais completos do projeto porque combina lock pessimista (findByIdAndUserIdForUpdate), estado de segurança (AccountSecurityState), OTP com hash, comparação em tempo constante
  (MessageDigest.isEqual) e notificação por e-mail.
  • Participantes sugeridos: Cliente → AccountController → AccountService → AccountRepository → AccountSecurityStateRepository → HashUtils → NotificationService
  • Pontos-chave do fluxo:
      • Etapa 1 (Solicitação): trava a conta, valida bloqueio/cooldown, garante que não está CLOSED e que balance == 0, gera código de 6 dígitos + hash, salva estado e dispara NotificationService.sendAccountCodeClosure.
      • Etapa 2 (Confirmação): trava a conta, revalida regras e expiração do código, compara hashes com MessageDigest.isEqual (registrando falha com noRollbackFor se divergir), executa account.closeAccount() e limpa o código.

 4. Cadastro e Ativação de Usuário

  • Onde está: UserController.create / activateUserAccount → UserService
  • Por que escolher: Ilustra muito bem proteção contra enumeração de contas (202 Accepted com resposta genérica GENERIC_RESPONSE e envio de sendDuplicateRegistrationAlert se e-mail ou CPF já existirem) seguido pela ativação
  com validação de expiração e bloqueio por tentativas inválidas.

  5. Alternativas / Complementos interessantes

  Se quiser mais um diagrama (ou substituir um dos anteriores dependendo do foco da sua apresentação):

  • Troca de E-mail em Duas Etapas (UserService.changeEmail + confirmChangeEmail): bem parecido com o encerramento de conta, com o diferencial de validar a senha atual na solicitação e enviar um alerta de segurança para o e-
  mail antigo (sendEmailChangeAlert) após confirmar.
  • Ciclo de Sessão JWT (Filtro + Refresh + Logout) (JwtAuthFilter.doFilterInternal + AuthService.refreshToken / logout): ótimo diagrama transversal para mostrar como tokenVersion invalida tokens antigos no logout.