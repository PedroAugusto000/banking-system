# Package Organization

**Base package:** `io.gitlab.pedroaugusto000.bankingsystem`

O projeto segue uma arquitetura modular por domínio (*package by feature* / *domain-first*), em que cada domínio de negócio agrupa suas próprias camadas (`controller`, `service`, `repository`, `model`, `dto`, `exception`). Além dos domínios, há dois pacotes transversais: `application` (infraestrutura, configurações e tratamento global da aplicação) e `common` (componentes e utilitários compartilhados entre domínios).

## Visão Geral

```text
io.gitlab.pedroaugusto000.bankingsystem
├── BankingsystemApplication        # Classe principal (@SpringBootApplication)
├── application                     # Infraestrutura transversal e configuração global
├── common                          # Componentes e utilitários reutilizáveis entre domínios
├── auth                            # Autenticação, JWT, validação de senha e controle de acesso
├── user                            # Cadastro, ativação, perfil, credenciais e desativação de usuários
├── account                         # Abertura, consulta, saldo e encerramento de contas bancárias
└── transaction                     # Depósitos, saques, transferências, detalhes e extratos
```

---

## 1. `application` — Infraestrutura Compartilhada

Centraliza configurações globais do Spring, tratamento padronizado de erros HTTP, envio de e-mails/notificações e DTOs/exceções genéricas da API.

| Subpacote | Classes | Responsabilidade |
|---|---|---|
| `config` | `ClockConfig`, `JpaAuditingConfig` | Beans globais de `Clock` (UTC) e habilitação de auditoria JPA (`@CreatedDate`, `@LastModifiedDate`). |
| `dto` | `CodeRequestDTO`, `ErrorResponseDTO`, `ErrorValidationDTO`, `FieldErrorDTO`, `MessageResponseDTO` | DTOs compartilhados de requisição de código e respostas padronizadas de sucesso, erro e validação. |
| `email` | `EmailService`, `EmailServiceImpl` | Abstração e implementação síncrona de envio de e-mails via `JavaMailSender`. |
| `exception` | `BusinessException`, `ResourceNotFoundException`, `SendEmailException` | Exceções base reutilizáveis para regras de negócio, recursos não encontrados e falhas de envio de e-mail. |
| `handler` | `GlobalExceptionHandler` | `@RestControllerAdvice` responsável por traduzir exceções de negócio, validação, lock otimista e HTTP em `ErrorResponseDTO` / `ErrorValidationDTO`. |
| `notification` | `NotificationService`, `NotificationServiceImpl` | Composição e disparo de notificações transacionais por e-mail (ativação, troca de e-mail, alertas de segurança e encerramento de conta). |
| `security` | `SecurityConfig` | Cadeia de filtros do Spring Security (stateless, CSRF desabilitado, rotas públicas/autenticadas, `PasswordEncoder` BCrypt e `AuthenticationManager`). |
| `seeder` | `DevDataSeeder` | Popula usuários iniciais no perfil `dev` via `CommandLineRunner`. |

---

## 2. `common` — Utilitários e Modelos Compartilhados

Componentes independentes de infraestrutura web reutilizados por múltiplos domínios.

| Subpacote | Classes | Responsabilidade |
|---|---|---|
| `model` | `AttemptLimiter` | Objeto `@Embeddable` para controle de tentativas falhas, cooldown e bloqueio temporário (`attempts`, `blockedUntil`), usado em `UserSecurityState` e `AccountSecurityState`. |
| `util` | `HashUtils` | Geração de hash SHA-256 em hexadecimal (`generateTokenHash`) para códigos de verificação. |

---

## 3. `auth` — Autenticação e Autorização

Responsável por login, renovação de sessão (refresh token), logout, geração/validação de JWT e integração com o Spring Security.

| Subpacote | Classes | Responsabilidade |
|---|---|---|
| `controller` | `AuthController` | Endpoints `/api/auth/login`, `/api/auth/refresh` e `/api/auth/logout`. |
| `dto` | `LoginRequestDTO`, `LoginResponseDTO`, `RefreshRequestDTO`, `RefreshResponseDTO` | Contratos de entrada e saída para login e renovação de tokens. |
| `exception` | `InvalidAccessTokenException`, `InvalidCredentialsException`, `InvalidRefreshTokenException`, `UserLockedException` | Exceções específicas de autenticação, token inválido e bloqueio por excesso de tentativas. |
| `security` | `CustomAccessDeniedHandler`, `CustomAuthenticationEntryPoint`, `CustomUserDetails`, `CustomUserDetailsService` | Adaptação de `User` para `UserDetails`, carga por CPF/ID e respostas JSON `401`/`403`. |
| `security.filter` | `JwtAuthFilter` | Filtro `OncePerRequestFilter` que valida JWT (`type = ACCESS`), status `ACTIVE` e `tokenVersion` do usuário. |
| `service` | `AuthService`, `JwtService` | Regras de login com lockout, emissão/validação de tokens HMAC-SHA256, refresh e invalidação de sessões. |
| `validation` | `ValidPassword`, `PasswordValidator` | Anotação e validador Bean Validation para política de complexidade de senha. |

---

## 4. `user` — Gestão de Usuários

Gerencia todo o ciclo de vida do usuário: cadastro, ativação por código, consulta/atualização de perfil, alteração de senha e e-mail e desativação lógica.

| Subpacote | Classes | Responsabilidade |
|---|---|---|
| `controller` | `UserController` | Endpoints sob `/api/users` (cadastro, ativação, reenvio de código e operações em `/me`). |
| `dto` | `EmailRequestDTO`, `UserActivateAccountDTO`, `UserChangeEmailDTO`, `UserChangePasswordDTO`, `UserRequestDTO`, `UserResponseDTO`, `UserUpdateDTO`, `VerificationCodeEmailChangeDTO` | Contratos de entrada e saída das operações de usuário (com normalização de e-mail para minúsculas onde aplicável). |
| `exception` | `ActiveAccountWithBalanceException`, `ChangeEmailBlockedException`, `ChangeEmailConfirmBlockedException`, `EmailAlreadyInUseException`, `ExpiredCodeException`, `InvalidActivationCodeException`, `InvalidCodeEmailChangeException`, `InvalidCurrentPasswordException`, `NoPendingEmailChangeException`, `SameEmailException`, `SamePasswordException` | Violações de regras de negócio dos fluxos de ativação, credenciais, troca de e-mail e desativação. |
| `model` | `User`, `UserSecurityState` | Entidade principal de usuário (`tokenVersion`, status, dados cadastrais) e estado de segurança (hashes de códigos, cooldowns e limitadores). |
| `model.enums` | `Status` | Estados do usuário (`PENDING_VERIFICATION`, `ACTIVE`, `INACTIVE`). |
| `repository` | `UserRepository`, `SecurityStateRepository` | Persistência JPA e consultas com lock pessimista (`FOR UPDATE`) para usuário e estado de segurança. |
| `service` | `UserRegistrationService`, `UserService` | Coordenação transacional dos fluxos de usuário; `UserRegistrationService` isola tratamento de violação de unicidade no cadastro. |

---

## 5. `account` — Contas Bancárias

Gerencia abertura de contas (`CHECKING` / `SAVING`), listagem, consulta por ID, consulta de saldo e encerramento em duas etapas com verificação por código.

| Subpacote | Classes | Responsabilidade |
|---|---|---|
| `controller` | `AccountController` | Endpoints sob `/api/accounts` (criação, listagem, detalhes, saldo, `closure-request` e `closure-confirmation`). |
| `dto` | `AccountRequestDTO`, `AccountResponseDTO`, `BalanceResponseDTO`, `ClosureAccountResponseDTO` | Contratos de criação, visualização de conta, saldo e confirmação de encerramento. |
| `exception` | `AccountAlreadyClosedException`, `AccountHasBalanceException`, `AccountTypeAlreadyExistException`, `ClosureAccountBlockedException`, `ExpiredClosureCodeException`, `InvalidClosureCodeException`, `NoPendingClosureException` | Regras de unicidade de tipo ativo, impedimento de encerramento com saldo/já encerrada e validação/bloqueio do código de encerramento. |
| `model` | `Account`, `AccountSecurityState` | Entidade de conta (número de 9 dígitos, saldo, `@Version` para lock otimista, métodos `deposit`/`withdraw`/`closeAccount`) e estado de segurança do encerramento. |
| `model.enums` | `AccountStatus`, `AccountType` | Status da conta (`ACTIVE`, `CLOSED`) e tipos (`CHECKING`, `SAVING`). |
| `repository` | `AccountRepository`, `AccountSecurityStateRepository` | Consultas por usuário, geração/verificação de número de conta e locks pessimistas (`findByIdForUpdate`, `findByIdAndUserIdForUpdate`, `findAllByIdForUpdate`). |
| `service` | `AccountRegistrationService`, `AccountService` | Regras de abertura (com tratamento da constraint `uk_account_user_type_active`), consultas e fluxo de encerramento em duas etapas. |

---

## 6. `transaction` — Transações Financeiras

Executa movimentações financeiras com consistência transacional e consulta de histórico/extrato.

| Subpacote | Classes | Responsabilidade |
|---|---|---|
| `controller` | `TransactionController` | Endpoints sob `/api/transactions` (`deposit`, `withdraw`, `transfer/{accountId}`, detalhes e `statement/{accountId}`). |
| `dto` | `DepositRequestDTO`, `TransactionResponseDTO`, `TransferFundRequestDTO`, `WithdrawRequestDTO` | Contratos de depósito, saque, transferência e representação de transações (com padronização de escala monetária para 2 casas). |
| `exception` | `AccountNotActiveException`, `ConcurrentTransactionException`, `InsufficientBalanceException`, `InvalidDateRangeException`, `SameAccountTransferException` | Regras de status ativo, saldo suficiente, transferência para mesma conta, conflito concorrente e intervalo de datas no extrato. |
| `model` | `Transaction` | Entidade imutável de registro financeiro (`fromAccountId`, `toAccountId`, `amount`, `currency`, `type`, `status`, `description`, `createdAt`). |
| `model.enums` | `TransactionStatus`, `TransactionType` | Status (`PENDING`, `COMPLETED`, `FAILED`) e tipos (`DEPOSIT`, `WITHDRAWAL`, `TRANSFER`). |
| `repository` | `TransactionRepository` | Persistência JPA, consulta de transação por participante e suporte a `JpaSpecificationExecutor`. |
| `repository.specs` | `TransactionSpecification` | `Specification`s dinâmicas para filtragem de extrato por conta envolvida e intervalo de datas (`startDate`, `endDate`). |
| `service` | `TransactionService` | Lógica transacional de depósito, saque, transferência (com lock ordenado por `id` para evitar deadlocks), detalhes e extrato paginado. |
