# Backend Project Rules (taegutec_mng)

## 1. Tech Stack & Environment

- Language: Java 17 (do not upgrade or suggest Java 21+ syntax)
- Framework: Spring Boot 3, Spring Security, Spring Data JPA, QueryDSL, MapStruct, ShedLock
- Build Tool: Maven (Multi-module)
- Database: MSSQL (default), IBM DB2 (secondary)
- Messaging: RabbitMQ

## 2. Module Architecture & Boundaries

- `mng-api`: REST controllers (`web/controller`), RabbitMQ listeners/dispatchers (`rabbitmq`), schedulers (`schedule`), AOP, filters, JWT, orchestration services (`service`), business strategies (`strategy/impl`), API DTOs (`dto/insert`, `dto/powder`), VOs (`vo`).
- `mng-common`: Shared constants, enums, custom exceptions/error codes (`error`), global exception handler (`handler`), common response/request formats (`format`), records, pure utilities (`Utils`).
- `mng-domain`: Pure business rules, domain models (`model`), commands (`command`), repository interfaces (`repository`). Keep framework/infra dependencies minimal.
- `mng-infra`: Multi-DataSource configs (`config`), persistence adapters (`persistence/adapter`), mappers (`persistence/mapper`), QueryDSL custom repositories (`persistence/repository`).
  - Default DB (MSSQL): `persistence/entity`, `persistence/springdatajpa`
  - DB2: `persistence/db2entity/{insert|powder}`, `persistence/db2springdatajpa/{insert|powder}`
- `asset`: Infrastructure configs, DDL/DML scripts (`database/DB2`, `database/MSSQL`, `database/ShedLock`), Docker configs, RabbitMQ definitions, batch scripts.

## 3. Coding Conventions (Strict)

- **No Lambdas or Java Streams:** Prefer explicit imperative `for` loops and `if-else` control flow over Java Stream pipelines (`.stream()`, `.map()`, `.filter()`, etc.) and lambda expressions.
- **Process Separation:** Respect `insert` and `powder` package separation under `dto`, `vo`, `db2entity`, and `db2springdatajpa`.
- **Enum over Hardcoded Strings:** Reuse existing enums in `mng-common/.../enums` or constants in `mng-common/.../constants` instead of hardcoding string literals.
- **Domain/Infra Separation:** Do not leak JPA `@Entity` classes directly into `mng-api` controllers or responses. Use `persistence/mapper` to convert between Entity and Domain Model, and return DTOs/standard response wrappers.
- **DataSource Isolation:** Verify whether a query targets MSSQL (`entity`/`springdatajpa`) or DB2 (`db2entity`/`db2springdatajpa`) before creating repositories or entities.

## 4. Workflow & Safety

- Before modifying code, present a concise plan listing exact target modules and file paths.
- Do not modify `asset/database` DDL scripts, `config`, or `pom.xml` dependencies unless explicitly requested.
- Do not add unnecessary libraries or refactor unrelated files.
