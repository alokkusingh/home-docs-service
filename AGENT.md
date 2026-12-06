# Agent Guide

## Scope
- This is a Spring Boot service in the Home Stack with JPA, security, database, and shared `home-commons` dependencies; use the source and `pom.xml` to confirm behavior because the current `README.md` contains generic/copied build instructions.
- The Maven compiler is configured for Java 21.

## Development
- Build with `./mvnw clean package`; run focused tests with `./mvnw test` when changing behavior.
- Keep database settings and credentials external to source control. Do not use production services or personal data for local tests.
- Before changing routes or DTOs, verify the actual implementation and callers rather than relying solely on the README wording.