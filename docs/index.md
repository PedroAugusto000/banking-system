Banking System v0.1 is a RESTful backend API for a banking system, built
with Java and SpringBoot. It provides a foundation for essential banking
operations, including user authentication, account management, and
financial transactions.

The project aims to demonstrate the implementation of a structure and
secure backend architecture, applying authentication mechanism, business
rules, data persistence, and transaction management.

**Objectives:**

- Provide essential banking operations through a RESTful API;

- Implement secure user authentication and session management;

- Manage user profiles and bank accounts;

- Support financial transactions between accounts;

- Establish a scalable foundation for future features and improvements.

**System Features:**

1.  ***Authentication:***

    1.  Login: Authenticate users and establish an authenticated
        session.

    2.  Refresh Token: Renew user sessions without required new
        credentials.

    3.  Logout: Invalidate the current authenticated session.

2.  **User management:**

    1.  User registration: Create a new user account.

    2.  Account activation: Activate newly registered users through an
        email verification code.

    3.  Retrieve the authenticated user’s profile.

    4.  Update user profile information, currently supporting name
        changes.

    5.  Password Change: Allow users to change their account password.

    6.  Email Change: Request and confirm email address changes.

    7.  User Deactivation: Deactivate user accounts.

3.  **Account management:**

    1.  Account creation: Create bank accounts of different types
        (Checking or Saving).

    2.  Account listing: Retrieve all bank accounts associated with the
        authenticated user.

    3.  Account retrieval: Retrieve a specific bank account by its ID.

    4.  Balance Inquiry: Retrieve the current balance of a bank account.

    5.  Account Closure: Request and confirm bank account closure.

4.  **Transaction management:**

    1.  Deposit: Add funds to a bank account through external deposits.

    2.  Withdrawal: Withdraw funds from a bank account.

    3.  Transfer: Transfer funds between bank accounts.

    4.  Transaction details: Retrieve transaction information, including
        sender, recipient, amount, currency, transaction type, and other
        relevant details.

    5.  Account statement: Retrieve a paginated list of transaction
        associated with a bank account.

Technology Stack

|  |  |
|----|----|
| Intellij IDEA | IDE used in development. |
| Java JDK 21 | Programming language and runtime environment. |
| Spring Boot 4.1.1 | Main application framework. |
| Spring Boot Starter Test | Testing support for unit and integration tests. |
| Spring Security Test | Testing utilities for Spring Security features and authentication. |
| Spring Boot WebMVC Test | Testing support for Spring MVC controllers and web layer components. |
| Spring Data JPA | Data persistence and access. |
| Spring Security | Authentication and Authorization. |
| JWT | Token-based authentication. |
| PostgreSQL 16 | Database used in production. |
| pgAdmin4 | PostgreSQL database management and administration. |
| Docker | Containerization and environment configuration. |
| Maven | Dependency and build management. |
| Gitlab CI/CD | Future continuous integration and continuous delivery setup. |
| Mailpit | Local SMTP server for development and testing. |