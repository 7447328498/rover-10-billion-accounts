\# ROVER CHALLENGE

\## 10 Billion Accounts: Fast, Race-Free Username and Email Availability



\*\*Prepared by:\*\* Ankita Shinde  

\*\*Date:\*\* December 9, 2026  

\*\*Problem Selected:\*\* Problem 1 – 10 Billion Accounts



\---



\## 1. Executive Summary



This document proposes a scalable system for checking username and email availability and preventing duplicate registrations at very large scale.



The system is designed around three core requirements:



1\. \*\*Fast availability checks:\*\* Users should receive quick responses when checking whether a username or email is available.

2\. \*\*Race-free registration:\*\* Two concurrent requests must never successfully claim the same username or email.

3\. \*\*Global accuracy:\*\* Uniqueness must be maintained even when requests originate from different regions.



The proposed architecture uses:



\- Stateless API services for request handling.

\- Redis for caching previously confirmed taken identifiers.

\- A distributed SQL database as the authoritative source of truth.

\- Atomic transactions and database uniqueness constraints to prevent duplicate claims.

\- Partitioning to distribute data and workload.

\- A transactional outbox for reliable cache invalidation and event processing.



A local prototype has also been implemented using React, Spring Boot, PostgreSQL, and Redis. It demonstrates the core availability and concurrency-control logic.



\*\*Important:\*\* The production architecture is a design proposal. The local prototype has not been deployed or load-tested at 10 billion accounts.



\---



\## 2. Problem Understanding



At a scale of 10 billion accounts, checking username and email availability becomes a significant distributed-systems challenge.



A simple availability check is not enough to guarantee uniqueness.



For example:



\- User A checks whether `ankita123` is available.

\- User B checks the same username at nearly the same time.

\- Both requests may receive an available response.

\- Both users then attempt registration.



If the system does not enforce uniqueness during the actual registration transaction, duplicate accounts may be created.



Therefore, availability checking and registration must be treated as separate operations.



An availability response is only a snapshot. The final registration transaction must atomically claim the requested identifiers.



\---



\## 3. Functional and Non-Functional Requirements



\### Functional Requirements



\- Check username availability.

\- Check email availability.

\- Register an account with both identifiers.

\- Prevent duplicate usernames and emails.

\- Support concurrent registration requests.

\- Handle retry requests safely through idempotency keys.

\- Support identifier changes and account closure according to a defined ownership policy.



\### Non-Functional Requirements



\- Low-latency availability checks.

\- High availability across regions.

\- Strong uniqueness guarantees.

\- Horizontal scalability.

\- Fault tolerance.

\- Secure handling of user credentials and identifiers.

\- Observability and operational monitoring.



\---



\## 4. Proposed High-Level Architecture



\### Main Components



\*\*1. Client Application\*\*



The client sends availability and registration requests through HTTPS APIs.



\*\*2. Global DNS / Anycast Routing\*\*



Routes users to an appropriate regional entry point.



\*\*3. API Gateway and WAF\*\*



Handles authentication where applicable, request validation, rate limiting, bot protection, and traffic routing.



\*\*4. Regional Stateless API Services\*\*



Process availability and registration requests. Stateless services can scale horizontally.



\*\*5. Availability Service\*\*



Normalizes identifiers, checks the Redis cache, and queries the authoritative database when required.



\*\*6. Registration Service\*\*



Coordinates account creation and atomically claims both username and email.



\*\*7. Redis Cache\*\*



Stores only confirmed taken identifiers. Redis is an optimization and is never the source of truth.



\*\*8. Distributed SQL Database\*\*



Maintains authoritative identifier ownership and account records. Unique constraints and serializable transactions enforce correctness.



\*\*9. Transactional Outbox / Change Events\*\*



Publishes committed changes for cache invalidation, auditing, and downstream processing.



\### Request Flow



```text

&#x20;                 CLIENT

&#x20;                    |

&#x20;                    v

&#x20;            GLOBAL ROUTING

&#x20;                    |

&#x20;                    v

&#x20;            API GATEWAY / WAF

&#x20;                    |

&#x20;                    v

&#x20;         REGIONAL API SERVICES

&#x20;                    |

&#x20;            +-------+-------+

&#x20;            |               |

&#x20;            v               v

&#x20;      AVAILABILITY       REGISTRATION

&#x20;         SERVICE           SERVICE

&#x20;            |               |

&#x20;            v               |

&#x20;         REDIS              |

&#x20;            |               |

&#x20;      Cache Miss            |

&#x20;            |               |

&#x20;            v               v

&#x20;         DISTRIBUTED SQL DATABASE

&#x20;                    |

&#x20;                    v

&#x20;         TRANSACTIONAL OUTBOX

&#x20;                    |

&#x20;                    v

&#x20;         CACHE INVALIDATION

&#x20;         AND AUDIT EVENTS

```



\---



\## 5. Data Model



\### A. IdentifierClaims



Stores ownership of usernames and email addresses.



| Field | Description |

|---|---|

| identifier\_type | USERNAME or EMAIL |

| lookup\_hash | Deterministic keyed hash of normalized identifier |

| account\_id | Owner account ID |

| claim\_status | ACTIVE, RELEASED or TOMBSTONED |

| created\_at | Claim creation timestamp |

| updated\_at | Last update timestamp |

| policy\_version | Normalization policy version |



\*\*Logical primary key:\*\*



`(identifier\_type, lookup\_hash)`



This key ensures that an identifier can have only one active owner under the defined claim policy.



\### B. Accounts



Stores account information.



| Field | Description |

|---|---|

| account\_id | Unique account ID |

| credential\_hash | Secure password hash |

| account\_status | Account status |

| created\_at | Account creation timestamp |

| profile\_reference | Reference to profile data |



\### C. RegistrationRequests



Stores idempotency information.



| Field | Description |

|---|---|

| idempotency\_key | Unique request key within its defined scope |

| request\_fingerprint | Fingerprint of the original request |

| account\_id | Created account reference |

| status | Request status |

| created\_at | Request timestamp |



This prevents duplicate account creation when clients retry the same registration request.



\### Identifier Hashing



Identifiers are normalized before hashing.



A keyed HMAC-SHA-256 can be used to generate deterministic lookup keys.



The HMAC secret is managed through a secure key-management system such as KMS or HSM.



Recoverable email addresses, where required, should be encrypted separately.



Passwords must never be stored as plain text.



\---



\## 6. Partitioning and Scalability



The identifier registry is partitioned using a stable hash of:



`identifier\_type || normalized\_identifier`



This distributes identifier claims across logical partitions.



For example, the design may begin with 256 logical partitions, mapped to physical database splits based on workload and database capabilities.



The number is an initial design assumption, not a fixed production requirement.



\### Why Partitioning?



\- Distributes storage across database nodes.

\- Spreads read and write traffic.

\- Reduces pressure on individual partitions.

\- Supports horizontal scaling.

\- Helps isolate hot keys and uneven workloads.



Partition distribution, hot-key behaviour, and transaction contention must be monitored continuously.



\### Resharding



Partition changes should use versioned routing, migration, validation, and controlled cutover.



HMAC key rotation must also include a planned lookup-key migration strategy so existing identifiers remain discoverable.



\---



\## 7. Availability Check Flow



When a user checks a username or email:



1\. The API receives the identifier.

2\. The service validates and normalizes the input.

3\. It generates the deterministic lookup hash.

4\. It checks Redis for a confirmed TAKEN entry.

5\. If Redis confirms TAKEN, the API can return unavailable.

6\. If Redis has no entry, the service queries the authoritative database.

7\. The database result determines availability.

8\. If the identifier is taken, the result can be cached in Redis.

9\. If the identifier is available, it is not cached.



\### Why Cache Only TAKEN Identifiers?



A positive cache entry avoids repeated database reads for identifiers already known to be claimed.



Caching AVAILABLE results can create stale responses when another user claims the identifier immediately afterwards.



Even a TAKEN cache entry needs a clear lifecycle policy.



If identifiers can be released and reused, cache invalidation must be versioned and reliable. The authoritative database remains the final source of truth.



\*\*Redis is never allowed to decide that a registration is valid.\*\*



If Redis is unavailable, the service falls back to the authoritative database.



\---



\## 8. Race-Free Registration Flow



This is the most important part of the design.



Checking availability does not reserve an identifier.



The actual registration must claim the username and email atomically.



\### Registration Steps



1\. Receive username, email, password, and an idempotency key.

2\. Validate and normalize the username and email.

3\. Apply rate limits and abuse checks.

4\. Hash the password securely.

5\. Begin a serializable read-write transaction in the authoritative database.

6\. Check whether the idempotency key has already been processed.

7\. Insert the username claim.

8\. Insert the email claim.

9\. Create the account record.

10\. Store the idempotency result.

11\. Add the required outbox event.

12\. Commit the transaction.

13\. Return success only after the commit succeeds.



\### Handling Concurrent Requests



Suppose two requests attempt to register the same username.



Both requests may initially observe that the username is available.



However, both cannot successfully insert the same unique claim key.



The database enforces uniqueness during the transaction.



\- The first successful transaction claims the identifier.

\- The competing transaction encounters a unique-key conflict.

\- The competing transaction is rolled back.

\- No partial account or identifier claim is committed.



If either username or email cannot be claimed, the complete registration transaction must fail.



\### Cross-Partition Atomicity



Username and email hashes may route to different partitions.



Therefore, the selected production database must explicitly support atomic transactions across the partitions involved.



The database must provide the required serializable transaction semantics and global uniqueness guarantees.



A distributed SQL database such as Google Cloud Spanner is one possible implementation reference, subject to validation of its transaction, schema, and deployment characteristics.



A database that cannot provide the required cross-partition atomicity and uniqueness guarantees is not suitable for this design without additional coordination mechanisms.



\### Transaction Retries



Transient transaction aborts can be retried using bounded exponential backoff with jitter.



Unique-key conflicts are business conflicts, not transient failures, and should return a conflict response.



\---



\## 9. Global and Multi-Region Consistency



The system may serve users from multiple geographic regions.



However, regional availability must not compromise global uniqueness.



The authoritative database must provide a documented consistency model that prevents two regions from successfully claiming the same identifier.



\### Design Principles



\- Stateless API services can run in multiple regions.

\- All identifier claims must be coordinated through the authoritative database.

\- Successful registration is returned only after the authoritative transaction commits.

\- During network partitions or database unavailability, the system should fail closed with a retryable response rather than incorrectly reporting success.

\- Database topology must be selected based on latency, consistency, recovery, and availability requirements.



Strong global writes may require cross-region coordination and can increase latency.



This trade-off must be measured rather than hidden behind an assumed low-latency guarantee.



\---



\## 10. Capacity Planning Assumptions



The following numbers are illustrative planning assumptions, not measured production capacity.



| Metric | Initial Assumption |

|---|---:|

| Total accounts | 10 billion |

| Identifiers per account | 2 |

| Maximum current identifier claims | 20 billion |

| Availability checks | 1 million/second peak |

| Registrations | 20,000/second burst |

| Availability-to-registration ratio | 50:1 |



\### Storage Estimate



Assuming:



\- 10 billion account records at approximately 1 KB each.

\- 20 billion identifier claim records at approximately 200 bytes each.



Estimated logical storage:



\- Accounts: approximately 10 TB.

\- Identifier claims: approximately 4 TB.

\- Total: approximately 14 TB before indexes, replicas, backups, and operational overhead.



A rough 50–100 TB planning envelope may be used for initial discussion, but actual capacity must be determined through schema measurements, index overhead, replication requirements, retention policies, and workload benchmarks.



The assumed registration burst rate is not a claim of sustained daily throughput.



\---



\## 11. Reliability and Failure Handling



The system should include:



\- Multiple API instances across availability zones.

\- Database replication and documented recovery procedures.

\- Redis fallback to the authoritative database.

\- Bounded retries and exponential backoff.

\- Circuit breakers and request timeouts.

\- Rate limiting and abuse protection.

\- Backpressure and load shedding.

\- Monitoring of transaction aborts and unique-key conflicts.

\- Alerts for hot partitions, replication lag, and regional failures.



\### Important Failure Rule



If the authoritative database cannot verify or commit an operation, the system must not guess that an identifier is available or that registration succeeded.



Correctness takes priority over accepting an uncertain registration.



\---



\## 12. Security and Privacy



\- Use HTTPS/TLS for communication.

\- Encrypt data at rest.

\- Store passwords using a secure password hashing algorithm such as BCrypt or Argon2.

\- Use KMS/HSM-managed secrets for HMAC and encryption keys.

\- Apply least-privilege access to database and cache services.

\- Avoid logging raw passwords, tokens, or unnecessary personal identifiers.

\- Apply rate limits and bot protection to availability endpoints.

\- Define retention, deletion, and identifier-reuse policies.



\---



\## 13. API Design



\### Check Username



`GET /v1/availability/username?value=ankita123`



Example response:



```json

{

&#x20; "identifierType": "USERNAME",

&#x20; "available": true,

&#x20; "checkedAt": "2026-12-09T10:00:00Z"

}

```



\### Check Email



`GET /v1/availability/email?value=ankita@example.com`



Example response:



```json

{

&#x20; "identifierType": "EMAIL",

&#x20; "available": false,

&#x20; "checkedAt": "2026-12-09T10:00:00Z"

}

```



\### Register Account



`POST /v1/accounts`



Request:



```json

{

&#x20; "username": "ankita123",

&#x20; "email": "ankita@example.com",

&#x20; "password": "example-password"

}

```



The request also includes an `Idempotency-Key` header.



\### Response Codes



| HTTP Status | Meaning |

|---|---|

| 201 | Account successfully created |

| 409 | Username or email already claimed |

| 422 | Invalid input |

| 429 | Rate limit exceeded |

| 503 | Authoritative service temporarily unavailable |



An availability response is a point-in-time result. It does not reserve the identifier.



\---



\## 14. Prototype Implementation



A working local prototype has been implemented to demonstrate the core problem-solving approach.



\### Prototype Technology Stack



| Layer | Technology |

|---|---|

| Frontend | React + Vite |

| Backend | Java + Spring Boot |

| Database | PostgreSQL |

| Cache | Redis |

| Password Hashing | BCrypt |



\### Implemented Features



\- Username availability API.

\- Email availability API.

\- User registration API.

\- Input validation and normalization.

\- Password hashing using BCrypt.

\- PostgreSQL unique constraints for username and email.

\- Transactional registration flow.

\- Redis caching for confirmed taken identifiers.

\- Cache eviction after successful registration.

\- Conflict handling for duplicate registrations.

\- Concurrent registration test.



\### Concurrency Test



A local test sends 10 simultaneous registration requests using the same username.



Expected result:



\- 1 successful registration.

\- 9 conflict responses.



The same test is performed separately for the same email address.



This demonstrates that the database uniqueness constraints prevent duplicate claims under concurrent requests in the local prototype.



\### Prototype Limitations



The prototype does not demonstrate:



\- Storage of 10 billion accounts.

\- One million availability checks per second.

\- Production-grade distributed database transactions.

\- Global multi-region consistency.

\- Production failover and disaster recovery.

\- Production-scale partitioning and resharding.

\- Production latency or throughput guarantees.



The prototype validates core application behaviour. It is not a benchmark or proof of the proposed production capacity.



\---



\## 15. Production Rollout Strategy



A possible rollout sequence:



\*\*Phase 1 – Correctness\*\*



Validate identifier normalization, unique constraints, atomic registration, and idempotency.



\*\*Phase 2 – Performance\*\*



Benchmark availability checks, registration transactions, cache hit rates, and database contention.



\*\*Phase 3 – Distributed Deployment\*\*



Validate partitioning, cross-partition transactions, regional routing, and global consistency.



\*\*Phase 4 – Resilience\*\*



Test database failures, Redis failures, regional outages, traffic spikes, and recovery procedures.



\*\*Phase 5 – Scale Validation\*\*



Run workload simulations and capacity tests before increasing production traffic.



\---



\## 16. Trade-offs and Open Design Decisions



The following decisions require workload and product requirements before final production implementation:



1\. What percentage of traffic originates from each region?

2\. Are usernames and email addresses permanently reserved after account closure, or can they be reused?

3\. What are the required p95 and p99 latency targets?

4\. What are the recovery point objective (RPO) and recovery time objective (RTO)?

5\. What consistency and transaction guarantees does the selected database provide across partitions and regions?

6\. What normalization policy should apply to Unicode usernames and email addresses?



These decisions influence database topology, caching, transaction latency, and operational cost.



\---



\## 17. Conclusion



The proposed design separates fast availability reads from authoritative registration writes.



Redis improves read performance, while the distributed SQL database enforces identifier ownership and transactional correctness.



The most important guarantee is that username and email claims are committed atomically, with uniqueness enforced by the authoritative database.



The local React, Spring Boot, PostgreSQL, and Redis prototype demonstrates the core availability and race-condition prevention logic.



The production architecture extends these principles through distributed storage, partitioning, global consistency, and operational resilience.



The design aims to make username and email availability fast while ensuring that duplicate claims cannot be committed, even under concurrent registration requests.



\---



\*\*Repository:\*\* https://github.com/7447328498/rover-10-billion-accounts



\*\*Document Status:\*\* Proposed production architecture with a local functional prototype. Production-scale capacity and latency remain subject to implementation, benchmarking, and validation.

