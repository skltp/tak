# AGENTS.md

## Overview

TAK (Tjänsteadresseringskatalogen) is a service addressing catalog and part of SKLTP, a publicly available reference implementation. It resolves which service producer should handle a given service contract for a logical address. Deployers may adapt the reference implementation and its configuration to their own environments.

## Architecture

**Multi-module Maven project** (Java 17, Spring Boot 3.5):

| Module            | Role                                                              | Parent POM               |
|-------------------|-------------------------------------------------------------------|--------------------------|
| `tak-core`        | JPA entities, DAOs, facades — shared domain model                 | `tak-parent`             |
| `tak-schemas`     | WSDL/XSD contract definitions                                     | `tak-parent`             |
| `tak-services`    | SOAP/REST services (CXF) exposing TAK data + cache reset endpoint | `tak-spring-boot-parent` |
| `tak-web`         | Admin GUI (Spring MVC + Thymeleaf) for managing TAK entries       | `tak-spring-boot-parent` |
| `tak-monitor`     | Polls DB version and triggers `tak-services` cache resets         | `tak-spring-boot-parent` |
| `tak-integration` | Groovy-based TAK data export to SFTP, with an optional Helm CronJob    | `tak-parent`             |
| `report`         | Aggregated JaCoCo coverage report                                 | `tak-parent`             |

**Two-level POM hierarchy**: `tak-parent` (root) → `tak-spring-boot-parent` (adds Boot web/actuator deps) → deployable modules.

### Key domain entities (`tak-core/src/.../entity/`)
`Vagval`, `Anropsbehorighet`, `Tjanstekontrakt`, `Tjanstekomponent`, `LogiskAdress`, `AnropsAdress`, `RivTaProfil`, `Filter`, `Filtercategorization`, `PubVersion`

### Inter-component communication
- `tak-monitor` polls the database for new `PubVersion` entries and sends cache-reset requests to configured services.
- In Kubernetes, `tak-monitor` can use the Kubernetes API (`io.kubernetes:client-java`) to discover pods by label (`usePodLookup=true`) and call them directly.
- Outside Kubernetes, configure static reset URLs using `tak.monitor.reset.nodes[].url`.
- The AAA integration in `tak-web` is optional and is enabled by setting `aaa.url` to a valid HTTPS URL.
- JDBC-backed web sessions are enabled when `spring.session.store-type=jdbc`.

## Build & Run

```powershell
# Build the Maven reactor and package the application JARs (from repository root)
mvn clean package

# Local container setup (review environment-specific values in docker-compose.yml)
docker compose up --build

# Compose ports: tak-web=8001, tak-services=8002, MySQL=3306, phpMyAdmin=8081
# tak-web uses port 9090 with the dev profile when run directly

# Code coverage report
mvn clean verify -Ptest-coverage

# License header check/update
mvn license:check -Plicense
mvn license:format -Plicense
```

Spring profile `dev` is active by default when running via `spring-boot-maven-plugin`. Production containers use `-Dspring.profiles.active=production`.

## Deployment (Kubernetes + Helm)

- `helm/` contains the reference Kubernetes chart for `tak-web`, `tak-services`, and `tak-monitor`, with an optional export CronJob. It uses Traefik IngressRoute resources.
- The chart can be deployed directly or with an external environment-configuration layer. Keep environment-specific values and credentials outside the reference defaults.

Application containers run Java 17 and listen on port `8080` by default. The Helm chart configures Actuator on port `8089` and enables Prometheus metrics at `/actuator/prometheus`.

## Conventions

- **Dependency versions**: Prefer declaring shared dependency versions in the root `pom.xml` `<dependencyManagement>` or properties. A few module-specific build plugins or dependencies currently declare versions in their module POMs.
- **License headers**: Every `.java` file must carry the LGPL-2.1 header. Run `mvn license:format -Plicense` to auto-fix.
- **Logging**: Log4j2 with ECS JSON layout (`co.elastic.logging:log4j2-ecs-layout`). Never use `System.out`.
- **Tests**: JUnit 5 + Mockito. H2 in-memory DB used in `tak-core` tests. DBUnit for fixture data.
- **Helm configuration**: `_default_config_maps` provide chart defaults; add environment-specific `config_maps` and `secrets` through the deployment configuration.
- **tak-web code generation**: OpenAPI Generator produces AAA API interfaces and models from `tak-web/src/main/resources/aaa-spec.yaml`; the Feign client is implemented in the application. MapStruct handles entity↔DTO mapping.
- **Security**: `tak-web` uses Spring Security with forward-auth support and JDBC-backed sessions (`spring-session-jdbc`). Profile `forwardauth` activates header-based authentication; profile `setSecureSessions` enforces secure session cookies.

## File Patterns

| Pattern                                    | Purpose                                        |
|--------------------------------------------|------------------------------------------------|
| `tak-*/src/main/java/se/skltp/tak/**`      | Application source                             |
| `tak-*/src/test/java/**/*Test.java`        | Unit tests                                     |
| `helm/templates/*.yaml`                    | K8s manifest templates                         |
| `helm/values.yaml`                         | Helm chart defaults                            |
| `resources/sql/`                           | DB schema & seed scripts                       |
| `Jenkins.properties`                       | CI build metadata (SonarQube key, JDK, branch) |
| `tak-web/src/main/resources/aaa-spec.yaml` | OpenAPI spec for AAA client generation         |
