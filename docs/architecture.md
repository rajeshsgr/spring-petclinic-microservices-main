# Architecture

This document describes the Spring PetClinic microservices as they exist in this repository.
Sources: `docker-compose.yml`, the root `pom.xml`, each module's `pom.xml`, `application.yml`
and `src/main/java` tree, the per-service `Jenkinsfile`s and `.github/workflows/`.
Anything that could not be confirmed from the code is marked **TODO**.

Stack (from the root `pom.xml`): Spring Boot 4.2.0, Spring Cloud 2026.0.0, Java 17, Maven multi-module
build (`./mvnw`). Every Java package lives under `org.springframework.samples.petclinic`.

---

## 1. Services

The root `pom.xml` declares 8 modules. The ports are the host ports published in `docker-compose.yml`.

| Module | `spring.application.name` | Port (docker-compose) | Purpose |
|---|---|---|---|
| `spring-petclinic-config-server` | — (none set) | 8888 | Spring Cloud Config Server (`@EnableConfigServer`). Serves configuration from the Git repo `https://github.com/spring-petclinic/spring-petclinic-microservices-config` (branch `main`). The `native` profile reads from `file:///${GIT_REPO}` instead. |
| `spring-petclinic-discovery-server` | `discovery-server` | 8761 | Eureka service registry (`@EnableEurekaServer`). |
| `spring-petclinic-api-gateway` | `api-gateway` | 8085 → container 8080 | Spring Cloud Gateway (WebFlux). Routes `/api/**` to the backend services, hosts the Vue.js frontend (`src/main/resources/static`), and has one aggregating endpoint (`/api/gateway/owners/{ownerId}`). |
| `spring-petclinic-customers-service` | `customers-service` | 8081 | Owners, pets and pet types. Endpoints: `/owners`, `/owners/{ownerId}`, `/petTypes`, `/owners/{ownerId}/pets`, `/owners/*/pets/{petId}`. |
| `spring-petclinic-vets-service` | `vets-service` | 8083 | Vets and their specialties. Endpoint: `GET /vets` (cached in the `vets` cache). |
| `spring-petclinic-visits-service` | `visits-service` | 8082 | Visits per pet. Endpoints: `/owners/*/pets/{petId}/visits` (GET, POST) and `GET /pets/visits?petId=...`. |
| `spring-petclinic-genai-service` | `genai-service` | 8084 | Chatbot built on Spring AI with OpenAI / Azure OpenAI (`POST /chatclient`). Calls customers-service and vets-service, and uses a vector store (`vectorstore.json`). Needs `OPENAI_API_KEY` (and optionally `AZURE_OPENAI_KEY` / `AZURE_OPENAI_ENDPOINT`). |
| `spring-petclinic-admin-server` | `admin-server` | 9090 | Spring Boot Admin server (`@EnableAdminServer`) for monitoring the other services. |

`docker-compose.yml` also starts supporting containers that are not Maven modules:
`tracing-server` (Zipkin, 9411), `grafana-server` (3030 → 3000) and `prometheus-server` (9091 → 9090).

Notes on configuration source:
- **Service configuration is external to this repository.** The Config Server loads it from the
  upstream repo `spring-petclinic/spring-petclinic-microservices-config`, not from this fork. Ports,
  datasource settings and Eureka URLs therefore cannot be changed by editing files in this repo.
  To change them, fork the config repo and point the Config Server at the fork.

Notes on ports:
- Only config-server sets `server.port` (8888) in its own `application.yml`. The other services get
  their port from the external config repo. **TODO:** check the ports there (the README says the
  business services use a random port when run locally, outside Docker).
- The `docker.image.exposed.port` in the module poms doesn't always match docker-compose:
  api-gateway, vets-service and genai-service all declare `8081`, and visits-service inherits the root
  default `9090`. **TODO:** check whether this matters. It only sets the Dockerfile's `EXPOSE`.

---

## 2. Request flow

```
                       +------------------+
                       |  config-server   |  :8888  (Git-backed config)
                       +------------------+
                          ^  config is fetched at startup by every service below
                          |
                       +------------------+
                       | discovery-server |  :8761  (Eureka)
                       +------------------+
                          ^  every service registers here; lb:// URIs are resolved here
                          |
 Browser --HTTP--> +---------------+
  (Vue.js UI       |  api-gateway  |  :8080 in container (8085 on host)
   served by the   +---------------+
   gateway)          |  /api/customer/**  -> lb://customers-service
                     |  /api/vet/**       -> lb://vets-service
                     |  /api/visit/**     -> lb://visits-service
                     |  /api/genai/**     -> lb://genai-service
                     |  /api/gateway/owners/{id}  (aggregates customers + visits)
                     v
       customers-service   vets-service   visits-service   genai-service
                                                             |-> customers-service (owners, pets)
                                                             |-> vets-service (vets, for the vector store)
```

How it works:

1. **Startup / configuration.** Each service imports its configuration from the Config Server:
   - default profile: `optional:configserver:${CONFIG_SERVER_URL:http://localhost:8888/}`
   - `docker` profile (set by `docker/Dockerfile`): `configserver:http://config-server:8888`
   - `kubernetes` profile: reads `/config/application.yml` and `/config/<app-name>.yml`, and turns off
     both the Config Server and Eureka. discovery-server and config-server have no `kubernetes` profile.
2. **Registration.** Every service except config-server depends on
   `spring-cloud-starter-netflix-eureka-client` (or the Eureka server, for discovery-server) and
   registers with Eureka. **TODO:** the Eureka URL is not in this repo. It probably comes from the config repo.
   docker-compose starts config-server first, then discovery-server, then everything else, using health checks.
3. **Routing.** The browser loads the UI from the api-gateway and calls `/api/...`. Gateway routes in
   `spring-petclinic-api-gateway/src/main/resources/application.yml` use `lb://<service>` URIs, which
   are resolved through Eureka, and `StripPrefix=2`. For example, `/api/customer/owners` becomes
   `customers-service /owners`.
   - Default filters on all routes: a `CircuitBreaker` (`defaultCircuitBreaker`, falls back to
     `forward:/fallback`) and a `Retry` (1 retry on `SERVICE_UNAVAILABLE`, POST only).
   - The genai route has its own `genaiCircuitBreaker`.
4. **Aggregation.** `ApiGatewayController` (`GET /api/gateway/owners/{ownerId}`) uses a
   `@LoadBalanced WebClient` to get the owner from `http://customers-service/owners/{id}`. It then gets
   that owner's visits from `visits-service` (`pets/visits?petId=...`) and merges them. The visits call
   is wrapped in a Resilience4j circuit breaker that returns no visits if it fails.
5. **GenAI.** genai-service finds customers-service through `DiscoveryClient` (`AIDataProvider`) and
   calls vets-service with a `@LoadBalanced WebClient` (`VectorStoreController`).
6. **Observability.** Services include Zipkin tracing (`spring-boot-starter-zipkin`), Prometheus
   metrics (`micrometer-registry-prometheus`), the Spring Boot Admin client and Chaos Monkey. The admin
   client is off by default and only turned on in the `kubernetes` profile. **TODO:** check how the
   admin server finds services outside Kubernetes (probably through Eureka, since admin-server has
   `@EnableDiscoveryClient`).

---

## 3. Package layout inside a service

There is **no separate `service` layer** in the business services. The REST controllers (`*Resource`)
call Spring Data JPA repositories directly, and the repositories live in the `model` package next to
the entities, not in their own `repository` package.

customers-service (`org.springframework.samples.petclinic.customers`):

```
customers/
├── CustomersServiceApplication.java   # @SpringBootApplication, @EnableDiscoveryClient
├── config/MetricConfig.java           # metrics configuration
├── model/                             # JPA entities + repositories
│   ├── Owner.java, Pet.java, PetType.java          (@Entity: owners, pets, types)
│   └── OwnerRepository.java, PetRepository.java    (JpaRepository)
└── web/                               # REST controllers + request/response types
    ├── OwnerResource.java, PetResource.java        (@RestController)
    ├── OwnerRequest.java, PetRequest.java, PetDetails.java
    ├── ResourceNotFoundException.java
    └── mapper/Mapper.java, OwnerEntityMapper.java
```

vets-service (`...petclinic.vets`): `model/` (`Vet`, `Specialty`, `VetRepository`),
`web/` (`VetResource`), `system/` (`CacheConfig`, `VetsProperties`).

visits-service (`...petclinic.visits`): `model/` (`Visit`, `VisitRepository`), `web/` (`VisitResource`),
`config/` (`MetricConfig`).

api-gateway (`...petclinic.api`) uses a different layout:
`application/` (`CustomersServiceClient`, `VisitsServiceClient`: WebClient-based clients),
`boundary/web/` (`ApiGatewayController`, `FallbackController`), `dto/` (records such as
`OwnerDetails`, `PetDetails`, `Visits`).

genai-service (`...petclinic.genai`) is mostly flat: `PetclinicChatClient` (controller),
`AIDataProvider` (`@Service`), `PetclinicTools`, `VectorStoreController`, `AIBeanConfiguration`,
plus `dto/`.

config-server, discovery-server and admin-server each contain only an `*Application` class.

---

## 4. Database setup per service

| Service | Tables (from `db/*/schema.sql`) | Drivers on classpath |
|---|---|---|
| customers-service | `types`, `owners`, `pets` | HSQLDB, MySQL Connector/J |
| vets-service | `vets`, `specialties`, `vet_specialties` | HSQLDB, MySQL Connector/J |
| visits-service | `visits` | HSQLDB, MySQL Connector/J |
| genai-service | none (no schema scripts, no `@Entity` classes) | HSQLDB, MySQL Connector/J. **TODO:** check why it depends on `spring-boot-starter-data-jpa` |

- Each of the three data services has its own scripts under `src/main/resources/db/hsqldb/` and
  `db/mysql/` (`schema.sql` + `data.sql`).
- **Default: in-memory HSQLDB**, created and populated at startup (README, "Database configuration").
  The test profile (`src/test/resources/application-test.yml`) loads `db/hsqldb/schema.sql` and
  `data.sql`, with `ddl-auto: none`.
- **MySQL:** start the services with the `mysql` Spring profile. All three MySQL `schema.sql` files run
  `CREATE DATABASE IF NOT EXISTS petclinic; USE petclinic;`, so the three services share **one
  `petclinic` schema** and each owns different tables. Cross-service references, such as
  `visits.pet_id` pointing to a pet in customers-service, are plain columns, not foreign keys.
- **TODO:** the datasource URLs, credentials and `spring.sql.init` settings for the default and
  `mysql` profiles are not in this repo. They come from the external config repo.
- In Kubernetes, the Helm chart (`charts/petclinic`, `mysql.enabled`) can deploy MySQL instead of HSQLDB.

---

## 5. Building and testing one service

From the repo root:

```bash
./mvnw -B verify -pl <module> -am
# e.g.
./mvnw -B verify -pl spring-petclinic-customers-service -am
```

- `-pl <module>` builds only that module. `-am` also builds what it depends on, which is just the
  parent `spring-petclinic-microservices` pom, because no module depends on another module.
- `verify` compiles the code and runs the unit/integration tests (JUnit 5, Spring Boot test starters).
  Data-service tests use the `test` profile with HSQLDB.
- Java 17+ is required. The `maven-enforcer-plugin` checks this.
- To build a Docker image for one module:
  `./mvnw -B install -DskipTests -P buildDocker -pl <module> -am`. This uses `docker/Dockerfile` and tags
  the image `springcommunity/<artifactId>:latest`. The `buildImage` profile builds the image with
  Paketo buildpacks instead.

---

## 6. CI/CD

### Jenkins: one pipeline per service

Each module has its own `Jenkinsfile` (for example `spring-petclinic-customers-service/Jenkinsfile`).
They are all the same apart from `SERVICE` (the Maven module) and `COMPOSE_NAME` (the docker-compose
service name):

| Stage | Runs when | Command |
|---|---|---|
| Build & Test | the commit changes `${SERVICE}/**`, **or** a user started the build manually | `./mvnw -B verify -pl ${SERVICE} -am` |
| Build image | branch is `develop` **and** (same change/manual condition) | `./mvnw -B install -DskipTests -P buildDocker -pl ${SERVICE} -am` |
| Deploy | branch is `develop` **and** (same change/manual condition) | `docker-compose -p petclinic up -d --no-deps ${COMPOSE_NAME}` |

So **only `develop` deploys**. Other branches only build and test. Deployment restarts that one
service's container in the `petclinic` compose project on the Jenkins agent. It uses the locally built
`springcommunity/<service>:latest` image, which is the image name docker-compose expects.

**Jenkins setup (outside this repo):** Jenkins runs locally in Docker with the host Docker socket
mounted. There is one Multibranch Pipeline job per service (named after the service), each with
Script Path `spring-petclinic-<service>/Jenkinsfile`, GitHub credentials `github-creds`, a branch
name filter for `develop`, and a 1-minute scan trigger (polling, because GitHub cannot reach a local
Jenkins). Deploys go to the local Docker host.

**Known gap:** changes to the root `pom.xml`, `docker/` or `docker-compose.yml` do not start any
service build, because each pipeline only reacts to changes under its own `${SERVICE}/**` folder.

### GitHub Actions

- `.github/workflows/pr-naming.yml` runs on PRs into `develop` or `main` and checks:
  - the branch matches `^(feature|bugfix|hotfix)/US-[0-9]+-[a-z0-9-]+$`, for example
    `feature/US-7-owner-search`. PRs from `develop` itself (into `main`, for releases) are exempt;
  - the PR title starts with the same Jira key, for example `US-7 add owner search`;
  - the issue exists in Jira (needs the secrets `JIRA_BASE_URL`, `JIRA_USER_EMAIL`, `JIRA_API_TOKEN`).
  The check is named `validate` and is a required status check in the branch protection rules.
- `.github/workflows/maven-build.yml` runs `mvn -B package` for the whole project on pushes and PRs
  to `main`.
- Other workflows, inherited from upstream: `docker-publish.yml`, `helm-lint-test.yml`,
  `helm-kind-test.yml`, `check-pr-template.yml`. They are not part of this team's delivery flow
  (Jenkins builds and deploys). Do not modify them unless a spec says so.

### Branching model

Confirmed team flow: `feature|bugfix|hotfix/US-<n>-<slug>` → PR into `develop` (Jenkins builds and
deploys) → release PR `develop` → `main`. Work is tracked in Jira (project key `US`), and every branch,
commit and PR title carries the Jira issue key.

---

## 7. Constraints and known gaps

- **External configuration:** service configuration lives in the upstream config repo (see section 1).
  Do not add environment-specific settings to this repo.
- **No cross-service data access:** services talk to each other over REST (through the gateway or
  Eureka), never through each other's tables.
- **Shared-file changes are not built automatically** (see section 6).
- **genai-service needs `OPENAI_API_KEY`** to start successfully. Without it the service is not usable.
- **Local environment only:** the only deployment target today is the local Docker host. There is no
  registry push and no cloud deployment yet.
