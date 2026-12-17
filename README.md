# Banking System v0.1

RESTful backend API for a banking system, built with **Java** and **Spring Boot**. It provides a foundation for essential banking operations, including user authentication, account management, and financial transactions.

The project aims to demonstrate the implementation of a structured and secure backend architecture, applying authentication mechanisms, business rules, data persistence, and transaction management.

## Objectives

- Provide essential banking operations through a RESTful API
- Implement secure user authentication and session management
- Manage user profiles and bank accounts
- Support financial transactions between accounts
- Establish a scalable foundation for future features and improvements

## System Features

### Authentication

| Feature       | Description                                              |
|---------------|----------------------------------------------------------|
| Login         | Authenticate users and establish an authenticated session. |
| Refresh Token | Renew user sessions without requiring new credentials.   |
| Logout        | Invalidate the current authenticated session.            |

### User Management

| Feature            | Description                                                      |
|--------------------|------------------------------------------------------------------|
| Registration       | Create a new user account.                                       |
| Account Activation | Activate newly registered users through an email verification code. |
| Resend Activation Code | Resend an activation code to the user's email. |
| Get Profile        | Retrieve the authenticated user's profile.                       |
| Update Profile     | Update user profile information (currently supports name changes). |
| Change Password    | Allow users to change their account password.                    |
| Change Email       | Request and confirm email address changes.                       |
| Deactivation       | Deactivate user accounts.                                        |

### Account Management

| Feature         | Description                                                        |
|-----------------|--------------------------------------------------------------------|
| Account Creation | Create bank accounts of different types (Checking or Saving).     |
| Account Listing  | Retrieve all bank accounts associated with the authenticated user. |
| Account Retrieval | Retrieve a specific bank account by its ID.                      |
| Balance Inquiry  | Retrieve the current balance of a bank account.                    |
| Account Closure  | Request and confirm bank account closure.                          |

### Transaction Management

| Feature             | Description                                                                                          |
|---------------------|------------------------------------------------------------------------------------------------------|
| Deposit             | Add funds to a bank account through external deposits.                                               |
| Withdrawal          | Withdraw funds from a bank account.                                                                  |
| Transfer            | Transfer funds between bank accounts.                                                                |
| Transaction Details | Retrieve transaction information, including sender, recipient, amount, currency, type, and more.     |
| Account Statement   | Retrieve a paginated list of transactions associated with a bank account.                            |

## Technology Stack

| Category        | Technology               | Purpose                                                              |
|-----------------|--------------------------|----------------------------------------------------------------------|
| Language        | Java JDK 21              | Programming language and runtime environment.                        |
| Framework       | Spring Boot 4.1.1        | Main application framework.                                          |
| Persistence     | Spring Data JPA          | Data persistence and access.                                         |
| Security        | Spring Security          | Authentication and authorization.                                    |
| Security        | JWT                      | Token-based authentication.                                          |
| Database        | PostgreSQL 16            | Database used in production.                                         |
| Database        | pgAdmin4                 | PostgreSQL database management and administration.                   |
| Testing         | Spring Boot Starter Test | Support for unit and integration tests.                              |
| Testing         | Spring Security Test     | Testing utilities for Spring Security features and authentication.   |
| Testing         | Spring Boot WebMVC Test  | Testing support for Spring MVC controllers and web layer components. |
| Build / DevOps  | Maven                    | Dependency and build management.                                     |
| Build / DevOps  | Docker                   | Containerization and environment configuration.                      |
| Build / DevOps  | GitLab CI/CD             | Future continuous integration and delivery setup.                    |
| Dev tools       | IntelliJ IDEA            | IDE used in development.                                             |
| Dev tools       | Mailpit                  | Local SMTP server for development and testing.                       |

## Documentation

- [Roadmap](docs/ROADMAP.md)
- [Database](docs/application/database.md)
- [Workflow Diagram](docs/application/workflow-diagram.md)
- [Package Organization](docs/application/package.md)
- [Infrastructure](docs/application/infrastructure.md)
- [Authentication and Authorization](docs/application/authentication-and-authorization.md)
- API Contracts
  - [General](docs/api/general.md)
  - [Auth](docs/api/auth.md)
  - [Users](docs/api/users.md)
  - [Accounts](docs/api/accounts.md)
  - [Transactions](docs/api/transactions.md)
