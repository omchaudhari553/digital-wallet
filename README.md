# Digital Wallet System

A simple digital wallet backend system. Each user has one wallet. Money operations are safe even when many requests happen at the same time.

## What This Project Does

- User registration and login with JWT tokens
- Add money to wallet
- Transfer money between wallets
- View wallet balance and transaction history
- Admin can view all wallets and transactions

## Key Features

**Security:**
- JWT tokens for authentication
- Passwords encrypted with BCrypt
- Users can only access their own wallet
- Admin role for viewing all data

**Idempotency:**
- Prevents duplicate operations using unique keys
- Database ensures no duplicate transactions

**Concurrency:**
- Optimistic locking for balance updates
- Pessimistic locking for money transfers
- All money operations are atomic

## Technology

- Java 17
- Spring Boot 3.5.14
- Spring Data JPA
- Spring Security with JWT
- H2 Database (in-memory)
- JUnit 5 & Mockito for testing

## Project Structure

```
src/main/java/com/wallet/demo/
├── controller/     # REST API endpoints
├── dto/            # Request/Response objects
├── entity/         # Database tables (User, Wallet, Transaction)
├── exception/      # Error handling
├── repository/     # Database access
├── security/       # JWT and security config
└── service/        # Business logic
```

## Security Implementation

### How Authentication Works

1. **Register**: User signs up with email and password. Password is encrypted. A wallet is created automatically.
2. **Login**: User provides credentials. System generates a JWT token.
3. **Use Token**: User sends token in `Authorization: Bearer <token>` header for every request.
4. **Validate**: System checks token and allows access if valid.

### Security Components

- **JwtUtil**: Creates and validates JWT tokens
- **JwtAuthenticationFilter**: Checks token on every request
- **SecurityConfig**: Sets up which endpoints need authentication
- **PasswordEncoder**: Encrypts passwords with BCrypt

### Security Rules

- `/auth/register` and `/auth/login` - No authentication needed
- `/wallet/**` - USER role required
- `/admin/**` - ADMIN role required
- Wallet ID comes from logged-in user, not from request (prevents hacking)

## Idempotency Handling

### What is Idempotency?

Same request sent multiple times should only execute once. This prevents duplicate money operations.

### How It Works

1. Client sends a unique key in `Idempotency-Key` header
2. System checks if this key already exists in database
3. If key exists, reject the request (duplicate)
4. If key doesn't exist, process and save the key

### Database Constraint

```sql
CREATE UNIQUE INDEX idx_idempotency_key ON transactions(idempotency_key);
```

This ensures database prevents duplicate keys automatically.

## Concurrency Strategy

### Optimistic Locking

Wallet has a `version` field:

```java
@Entity
public class Wallet {
    @Id
    private Long id;
    
    private BigDecimal balance;
    
    @Version
    private Integer version = 0;
}
```

**How it works:**
- Each wallet has a version number
- When updating, JPA checks if version matches
- If version changed by another request, update fails
- This prevents lost updates

### Pessimistic Locking

For transfers, we lock the wallet row:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT w FROM Wallet w WHERE w.id = :id")
Optional<Wallet> findByIdWithLock(Long id);
```

**How it works:**
- Database row is locked during transaction
- No other request can modify that wallet
- Ensures atomic read-modify-write
- Prevents balance inconsistency

### Transaction Boundaries

All money operations use `@Transactional`:

```java
@Transactional
public TransactionResponse transferMoney(...) {
    // Lock sender wallet
    Wallet fromWallet = walletRepository.findByIdWithLock(fromWalletId);
    
    // Lock receiver wallet
    Wallet toWallet = walletRepository.findByIdWithLock(toWalletId);
    
    // Update balances
    fromWallet.setBalance(fromWallet.getBalance().subtract(amount));
    toWallet.setBalance(toWallet.getBalance().add(amount));
    
    // Save changes
    walletRepository.save(fromWallet);
    walletRepository.save(toWallet);
    
    // Create transaction record
    transactionRepository.save(transaction);
    
    return mapToResponse(transaction);
}
```

**What this means:**
- All operations happen together or none happen
- If anything fails, everything rolls back
- Locks are released after commit/rollback
- Balance is always consistent

## API Endpoints

### Authentication

**POST /auth/register**
```json
Request:
{
  "email": "user@example.com",
  "password": "password123"
}

Response:
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "email": "user@example.com",
  "role": "USER"
}
```

**POST /auth/login**
```json
Request:
{
  "email": "user@example.com",
  "password": "password123"
}

Response:
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "email": "user@example.com",
  "role": "USER"
}
```

### Wallet (USER Role)

**GET /wallet**
```
Headers: Authorization: Bearer <token>

Response:
{
  "id": 1,
  "userId": 1,
  "balance": 1000.00,
  "version": 0
}
```

**POST /wallet/add**
```
Headers: 
  Authorization: Bearer <token>
  Idempotency-Key: unique-key-123

Request:
{
  "amount": 500.00
}

Response:
{
  "id": 1,
  "userId": 1,
  "balance": 1500.00,
  "version": 1
}
```

### Transactions (USER Role)

**POST /wallet/transactions/transfer**
```
Headers:
  Authorization: Bearer <token>
  Idempotency-Key: unique-key-456

Request:
{
  "toWalletId": 2,
  "amount": 200.00
}

Response:
{
  "id": 1,
  "fromWallet": 1,
  "toWallet": 2,
  "amount": 200.00,
  "type": "TRANSFER",
  "status": "SUCCESS",
  "idempotencyKey": "unique-key-456",
  "createdAt": "2024-01-15T10:30:00"
}
```

**GET /wallet/transactions?page=0&size=10**
```
Headers: Authorization: Bearer <token>

Response:
[
  {
    "id": 1,
    "fromWallet": 1,
    "toWallet": 2,
    "amount": 200.00,
    "type": "TRANSFER",
    "status": "SUCCESS",
    "idempotencyKey": "unique-key-456",
    "createdAt": "2024-01-15T10:30:00"
  }
]
```

### Admin (ADMIN Role)

**GET /admin/wallets**
```
Headers: Authorization: Bearer <admin-token>

Response:
[
  {
    "id": 1,
    "userId": 1,
    "balance": 1000.00,
    "version": 0
  }
]
```

**GET /admin/transactions?page=0&size=10**
```
Headers: Authorization: Bearer <admin-token>

Response:
[
  {
    "id": 1,
    "fromWallet": 1,
    "toWallet": 2,
    "amount": 200.00,
    "type": "TRANSFER",
    "status": "SUCCESS"
  }
]
```

## How to Run

### Prerequisites
- Java 17 or higher
- Maven 3.6 or higher

### Steps

1. **Build the project**
```bash
mvn clean install
```

2. **Run the application**
```bash
mvn spring-boot:run
```

Application starts on `http://localhost:8080`

3. **Access H2 Console (Optional)**
- URL: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:walletdb`
- Username: `sa`
- Password: (empty)

### Run Tests
```bash
mvn test
```

## Test Coverage

- Service layer tests (AuthService, WalletService, TransactionService)
- Controller layer tests (AuthController, WalletController, TransactionController)
- 80%+ code coverage
- Tests cover success cases, error cases, and edge cases

## Error Handling

Global exception handler provides consistent error responses:

- **400 Bad Request**: Invalid input or validation errors
- **401 Unauthorized**: Invalid credentials or missing token
- **403 Forbidden**: Insufficient permissions
- **500 Internal Server Error**: Unexpected errors

**Error Response Format:**
```json
{
  "error": "Error message describing the issue"
}
```

## Why These Design Choices?

### Why H2 Database?
- Lightweight and fast
- No external setup needed
- Perfect for testing
- Easy to migrate to PostgreSQL/MySQL later

### Why JWT?
- Stateless (no session management)
- Easy to scale
- Industry standard for REST APIs
- Works well with microservices

### Why Optimistic + Pessimistic Locking?
- Optimistic: Better performance for general operations
- Pessimistic: Guarantees consistency for critical transfers
- Flexible approach based on operation type

### Why Database-Level Idempotency?
- Guarantees uniqueness under concurrent load
- No distributed locks needed
- Simple and reliable
- Uses database ACID properties

## Summary

This wallet system ensures:
- **Security**: JWT authentication, encrypted passwords, role-based access
- **Idempotency**: No duplicate operations using unique keys
- **Concurrency**: Balance consistency using optimistic and pessimistic locking
- **Atomicity**: Money transfers are all-or-nothing operations
- **Simplicity**: Clean code without complex abstractions, easy to understand
