Package Organization

Base package: io.gitlab.pedroaugusto000.bankingsystem

O projeto segue uma arquitetura modular por domínio (domain-first), onde
cada domínio de negócio possui seus próprios sub-packages de camadas.

Há também um módulo transversal (application) para infraestrutura
compartilhada.

\- bankingsystem (root)

\- application (infraestrutura compartilhada)

\- auth (autenticação e segurança)

\- user (gestão de usuários)

\- account (contas bancárias)

\- transaction (transações financeiras)

\- application

\|- config: Configurações globais do Spring (ClockConfig,
JpaAuditingConfig)

\|- dto: DTOs genéricos de resposta (ErrorResponseDTO,
MessageResponseDTO, FieldErrorDTO)

\|- email: Serviço de envio de e-mail (EmailService, EmailServiceImpl)

\|- exception: Exceções base reutilizávies (BusinessException,
ResourceNotFoundException, SendMailException)

\|- handler: Handler global de exceções (GlobalExceptionHandler)

\|- notification: Serviço de notificações (NotificationService,
NotificationServiceImpl)

\|- security: Configuração do Spring (SecurityConfig)

\|- seeder: Seeder de dados de desenvolvimento (DevDataSeeder)

\|- util: Utilitários gerais (HashUtils)

\- auth - Autenticação e Autorização: Responsável pelo fluxo de login,
JWT e controle de acesso.

\|-