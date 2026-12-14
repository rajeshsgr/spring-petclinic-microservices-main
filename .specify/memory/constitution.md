<!--
Sync Impact Report
- Version change: (unversioned template) → 1.0.0
- Modified principles (placeholder → new title):
  - [PRINCIPLE_1_NAME] → I. Java 17 / Spring Boot / Maven Multi-Module Stack
  - [PRINCIPLE_2_NAME] → II. Follow the Existing Service Layout
  - [PRINCIPLE_3_NAME] → III. Module Isolation & REST-Only Communication
  - [PRINCIPLE_4_NAME] → IV. Tested and Verified (NON-NEGOTIABLE)
  - [PRINCIPLE_5_NAME] → V. Protected Files & External Configuration
- Added principles:
  - VI. Input Validation & Secret Hygiene
  - VII. Branch, Commit & PR Conventions
- Added sections:
  - Architecture Constraints (was [SECTION_2_NAME])
  - Development Workflow & Quality Gates (was [SECTION_3_NAME])
  - Governance (filled in)
- Removed sections: none
- Templates: none modified (they read the constitution at runtime; out of scope for this command)
- Deferred TODOs: none. Ratification date set to the date this first version was adopted.
-->

# Spring PetClinic Microservices Constitution

## Core Principles

### I. Java 17 / Spring Boot / Maven Multi-Module Stack

- All code MUST target Java 17 and the Spring Boot / Spring Cloud versions declared in the root
  `pom.xml`. New languages, build tools or frameworks MUST NOT be introduced unless a spec says so.
- The project is a Maven multi-module build driven by the wrapper (`./mvnw`). A single service is
  built and tested with:
  `./mvnw -B verify -pl <module> -am`
  (for example `./mvnw -B verify -pl spring-petclinic-customers-service -am`).
- All Java packages MUST live under `org.springframework.samples.petclinic`.

**Rationale**: The same command is what each service's Jenkins pipeline runs, so a local green
`verify` predicts a green CI build.

### II. Follow the Existing Service Layout

- In the business services (customers, vets, visits), REST controllers (`*Resource`) MUST live in
  `web/`, and JPA entities together with their Spring Data repositories MUST live in `model/`.
  Request/response types and mappers stay in `web/` as they do today.
- Controllers call repositories directly. A new `service` layer, `repository` package or any other
  new package structure MUST NOT be introduced unless the spec explicitly requires it.
- Modules with a different existing layout (api-gateway: `application/`, `boundary/web/`, `dto/`;
  genai-service: mostly flat plus `dto/`) MUST keep their own layout. New code goes where the
  closest existing equivalent already lives.

**Rationale**: Consistency with `docs/architecture.md` §3 keeps the services small and predictable
and avoids speculative abstraction.

### III. Module Isolation & REST-Only Communication

- A change MUST touch only the module(s) named in the spec. Edits to any other module require the
  spec to be amended first.
- A service MUST NOT read or write another service's tables, even though the MySQL profile places
  all tables in one shared `petclinic` schema. Cross-service references stay plain ID columns, not
  foreign keys or joins.
- Services MUST communicate only over REST, routed through the api-gateway (`lb://` routes) or
  resolved through Eureka (`@LoadBalanced WebClient` / `DiscoveryClient`). Shared libraries or
  module-to-module Maven dependencies MUST NOT be added.

**Rationale**: Each service is built, imaged and deployed by its own pipeline, which only reacts to
changes in its own folder. Coupling services through data or code breaks independent deployment.

### IV. Tested and Verified (NON-NEGOTIABLE)

- Every new public method and every new or changed REST endpoint MUST have a JUnit 5 test.
- Tests that touch data MUST use the `test` Spring profile with in-memory HSQLDB (the
  `db/hsqldb/schema.sql` and `data.sql` scripts). Tests MUST NOT require MySQL, a running Config
  Server, Eureka or any other external service.
- `./mvnw -B verify -pl <module> -am` MUST pass for every changed module before a change is
  considered done. Tests MUST NOT be skipped, disabled or deleted to make the build pass.

**Rationale**: `verify` is the gate Jenkins enforces before an image is built and deployed from
`develop`; a change that does not pass it locally cannot ship.

### V. Protected Files & External Configuration

- The following MUST NOT be edited unless the spec explicitly says so: any `Jenkinsfile`, anything
  under `.github/`, `docker-compose.yml`, the versions in the root `pom.xml`, and
  `docs/architecture.md`.
- Service configuration (ports, datasource URLs, credentials, Eureka URLs) lives in the external
  config repo served by the Config Server. Environment-specific settings MUST NOT be added to this
  repository's `application.yml` files or elsewhere.

**Rationale**: These files define the shared build, deploy and governance flow; changing them has
effects beyond a single service and is not covered by any single service's pipeline.

### VI. Input Validation & Secret Hygiene

- All request input (request bodies, path variables, query parameters) MUST be validated, using
  Bean Validation (`@Valid`, constraint annotations) or explicit checks, with invalid input
  rejected by a 4xx response.
- Secrets, API keys, tokens and passwords (for example `OPENAI_API_KEY`, Jira credentials) MUST NOT
  be committed in code, config, tests or docs. They are supplied through the environment or CI
  secrets only.

**Rationale**: The services are reachable through the public gateway, and leaked keys cannot be
reliably un-published once pushed.

### VII. Branch, Commit & PR Conventions

- Branches MUST be named `feature|bugfix|hotfix/US-<n>-<slug>`
  (regex `^(feature|bugfix|hotfix)/US-[0-9]+-[a-z0-9-]+$`).
- Every commit message and PR title MUST start with the Jira key `US-<n>` of that branch.
- Nobody pushes directly to `develop` or `main`. All changes reach `develop` through a PR; releases
  reach `main` through a `develop` → `main` PR.

**Rationale**: The `validate` required check enforces these rules on PRs, and only `develop`
deploys, so direct pushes would bypass both review and traceability to Jira.

## Architecture Constraints

- Topology (from `docs/architecture.md`): config-server → discovery-server (Eureka) → api-gateway →
  customers-service, vets-service, visits-service, genai-service; admin-server for monitoring.
- Data ownership: customers-service owns `types`, `owners`, `pets`; vets-service owns `vets`,
  `specialties`, `vet_specialties`; visits-service owns `visits`. genai-service owns no tables.
- Schema changes for a service go in that service's own `db/hsqldb/` and `db/mysql/` scripts.
- `docs/architecture.md` is the reference description of the system. Where a spec conflicts with
  it, the spec MUST call out the conflict explicitly.

## Development Workflow & Quality Gates

1. Work starts from a Jira issue (`US-<n>`) on a correctly named branch (Principle VII).
2. Each spec MUST name the module(s) it changes; plans and tasks MUST stay within them
   (Principle III).
3. Before a PR is opened: tests exist for all new public methods/endpoints and
   `./mvnw -B verify -pl <module> -am` passes for each changed module (Principle IV).
4. Reviewers MUST check the diff for: files outside the named modules, protected files
   (Principle V), new layers/packages (Principle II), unvalidated input or committed secrets
   (Principle VI).
5. PRs target `develop`; merging to `develop` triggers the per-service Jenkins build and deploy.

## Governance

- This constitution supersedes other development practices for this repository. Spec Kit plans
  MUST include a Constitution Check against these principles, and any deviation MUST be justified
  in the spec and approved in PR review.
- Amendments are made through a PR (following Principle VII) that updates this file, states the
  reason for the change, and bumps the version.
- Versioning follows semantic versioning: MAJOR for removing or redefining a principle, MINOR for
  adding a principle/section or materially expanding guidance, PATCH for clarifications and wording.
- Compliance is reviewed on every PR; `docs/architecture.md` is the runtime guidance for how the
  system is actually built.

**Version**: 1.0.0 | **Ratified**: 2026-12-13 | **Last Amended**: 2026-12-13
