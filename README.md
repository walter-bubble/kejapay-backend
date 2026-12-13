# KejaPay — Automated Rent Collection & Property Management Backend

KejaPay is a Spring Boot REST API built to automate residential and student hostel rent management in Kenya. It streamlines landlord-tenant unit assignments, bulk monthly rent invoicing, automated overdue tracking, M-Pesa Daraja STK Push rent payments, and digital rent receipts.

---

## Tech Stack & Architecture

- **Framework:** Java 25, Spring Boot 4.2, Spring Data JPA, Spring Security
- **Database:** PostgreSQL
- **Custom Reusable Starters:**
  - **`security-starter`:** Stateless JWT authentication, role-based access control (`LANDLORD` / `TENANT`), `@StrongPassword` validation, IP-based rate limiting, and standardized `ApiResponse` error envelopes.
  - **`PaymentKit`:** Event-driven Safaricom Daraja M-Pesa STK Push integration, active STK Push status polling, constant-time webhook authentication, and automated transaction ledger persistence.

---

## Core Features

### 1. Authentication & User Management
- Role-based registration (`LANDLORD` and `TENANT`) with Kenyan phone validation (`2547XXXXXXXX` / `2541XXXXXXXX`), National ID uniqueness enforcement, and strong password policies.
- Stateless JWT login with per-account brute-force protection and `GET /api/auth/me` profile resolution.
- Landlord-scoped tenant directory search (`GET /api/users/tenants?search=`) for effortless room assignment.

### 2. Property & Unit Management
- Landlords can create, update, and delete vacant units (with database-level composite uniqueness per property and room number).
- Assign tenants by numeric ID or by email/phone number, and vacate/unassign units cleanly when a lease ends.
- Tenants can view their currently assigned unit (`GET /api/units/my-unit`) or browse available `VACANT` rooms with landlord contact details.

### 3. Automated Monthly Billing & Digital Receipts
- Bulk monthly rent invoice generation (`POST /api/invoices/generate`) for all occupied units with duplicate-billing prevention (`409 Conflict`).
- Daily scheduled job (`Africa/Nairobi` timezone) automatically transitions past-due `UNPAID` invoices to `OVERDUE`.
- Landlord financial summary (`GET /api/invoices/summary`) reporting total collected, outstanding, and overdue balances.
- Printable digital rent receipts (`GET /api/invoices/{invoiceId}/receipt`) displaying the Safaricom M-Pesa receipt code.

### 4. M-Pesa STK Push Integration
- Initiates Daraja Lipa Na M-Pesa Online STK Push prompts (`POST /api/payments/pay-invoice`) with short 12-character references and duplicate-prompt guards.
- Real-time status polling (`GET /api/payments/{referenceId}/status`) backed by Daraja STK Query with built-in cooldown throttling.
- Event-driven settlement (`PaymentEventListener`) verifies paid amounts and marks invoices `PAID` automatically upon webhook or query confirmation.

---

## API Overview

| Method | Endpoint | Role | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Public | Register a new Landlord or Tenant |
| `POST` | `/api/auth/login` | Public | Authenticate and receive a JWT access token |
| `GET` | `/api/auth/me` | Authenticated | Fetch the logged-in user's profile |
| `GET` | `/api/users/tenants` | `LANDLORD` | Search registered tenants by name, email, or phone |
| `POST` | `/api/units` | `LANDLORD` | Create a new vacant rental unit |
| `GET` | `/api/units` | `LANDLORD` / `TENANT` | List landlord's units or browse vacant units |
| `GET` | `/api/units/my-unit` | `TENANT` | View the tenant's currently assigned unit |
| `PUT` | `/api/units/{unitId}` | `LANDLORD` | Update unit details |
| `DELETE` | `/api/units/{unitId}` | `LANDLORD` | Delete a vacant unit with no invoices |
| `PUT` | `/api/units/{unitId}/assign` | `LANDLORD` | Assign a tenant to a vacant unit via email/phone |
| `PUT` | `/api/units/{unitId}/vacate` | `LANDLORD` | Unassign current tenant and mark unit `VACANT` |
| `POST` | `/api/invoices/generate` | `LANDLORD` | Generate monthly rent invoices for occupied units |
| `GET` | `/api/invoices` | `LANDLORD` / `TENANT` | List invoices (filterable by `status` & `billingMonth`) |
| `GET` | `/api/invoices/summary` | `LANDLORD` | Fetch collected, outstanding, and overdue totals |
| `GET` | `/api/invoices/{id}/receipt` | `LANDLORD` / `TENANT` | Retrieve digital receipt for a `PAID` invoice |
| `POST` | `/api/payments/pay-invoice` | `TENANT` | Trigger an M-Pesa STK Push for an unpaid invoice |
| `GET` | `/api/payments/{ref}/status` | `TENANT` | Poll STK Push transaction status |

---

## Local Setup & Environment Variables

### Prerequisites
- Java 25+ & Maven 3.9+
- PostgreSQL 15+ (`kejapay_db`)
- Local `.m2` builds of `security-starter` and `PaymentKit`
- Public HTTPS tunnel (e.g., `ngrok`) for Safaricom Daraja sandbox callbacks

### Required Environment Variables

```env
DB_URL=jdbc:postgresql://localhost:5432/kejapay_db
DB_USERNAME=postgres
DB_PASSWORD=your_db_password

JWT_SECRET=your_base64_encoded_secret_at_least_32_bytes
CORS_ORIGINS=http://localhost:5173,http://localhost:3000

MPESA_ENV=sandbox
MPESA_CONSUMER_KEY=your_daraja_consumer_key
MPESA_CONSUMER_SECRET=your_daraja_consumer_secret
MPESA_SHORTCODE=174379
MPESA_PASSKEY=your_daraja_passkey
MPESA_WEBHOOK_SECRET=your_random_webhook_secret
MPESA_CALLBACK_BASE_URL=https://ngrok-free.app
```

### Run Locally

```bash
# Run unit tests
mvn test

# Start the application on http://localhost:8080
mvn spring-boot:run
```

---

## License

This project is licensed under the MIT License.
