\# Account Availability System – Rover Challenge



A prototype for fast username and email availability checks and race-free account registration, developed for the Rover Engineering Challenge – Problem 1: 10 Billion Accounts.



\## Problem Statement



Design a system that can:

\- Check username and email availability quickly.

\- Prevent duplicate username and email registrations.

\- Handle concurrent registration requests safely.

\- Maintain correctness as the system scales.



\## Technology Stack



| Layer | Technology |

|---|---|

| Frontend | React + Vite |

| Backend | Java + Spring Boot |

| Database | PostgreSQL |

| Cache | Redis |

| Password Hashing | BCrypt |



\## Key Features



\- Username availability check.

\- Email availability check.

\- Account registration API.

\- Input validation and normalization.

\- Password hashing using BCrypt.

\- PostgreSQL unique constraints.

\- Transactional registration.

\- Redis caching for confirmed taken identifiers.

\- Duplicate registration conflict handling.

\- Concurrent registration demonstration.



\## Architecture



The proposed production architecture and design decisions are documented here:



\[View Architecture Document](docs/architecture.md)



\*\*Note:\*\* The prototype uses PostgreSQL and Redis. The architecture document proposes distributed SQL for the production-scale design. The prototype has not been load-tested at 10 billion accounts.



\## API Endpoints



| Method | Endpoint | Purpose |

|---|---|---|

| GET | `/api/users/check-username?username=ankita123` | Check username |

| GET | `/api/users/check-email?email=ankita@example.com` | Check email |

| POST | `/api/users/register` | Register account |



\## Local Setup



\### Prerequisites



\- Java 21 or compatible configured project JDK

\- PostgreSQL

\- Redis

\- Node.js and npm



\### Backend



1\. Configure PostgreSQL and Redis connection settings in your local `application.properties`.

2\. Start PostgreSQL and Redis.

3\. Run:



```powershell

.\\mvnw.cmd spring-boot:run

```



\### Frontend



Open another terminal:



```powershell

cd frontend

npm install

npm run dev

```



\## Run Backend Tests



From the project root:



```powershell

.\\mvnw.cmd clean test

```



\## Concurrency Demonstration



The project includes a concurrent registration test that sends multiple requests for the same identifier.



Expected result for 10 simultaneous requests using the same username:

\- 1 successful registration.

\- 9 conflict responses.



The same scenario is tested separately for email.



\## Prototype Limitations



This is a local functional prototype. It does not demonstrate:

\- 10 billion account storage.

\- Million-request-per-second throughput.

\- Global multi-region consistency.

\- Production distributed transactions.

\- Production failover or disaster recovery.



Production-scale performance and capacity require further implementation, benchmarking, and validation.



\## Author



\*\*Ankita Shinde\*\*



Rover  Challenge – Problem 1: 10 Billion Accounts

