# Quickstart: validate US-10 owner last-name search

Contracts: [owners-list-api.md](contracts/owners-list-api.md), [owners-list-ui.md](contracts/owners-list-ui.md).
Data rules: [data-model.md](data-model.md).

## Prerequisites

- Java 17+, run from the repo root with the Maven wrapper.
- No MySQL, Config Server or Eureka needed for the automated tests (`test` profile, HSQLDB).

## 1. Automated checks (required gate, Constitution IV)

```bash
./mvnw -B verify -pl spring-petclinic-customers-service -am
./mvnw -B verify -pl spring-petclinic-api-gateway -am
```

Expected: both `BUILD SUCCESS`. The customers-service run includes the new owner search tests,
which cover (FR-012):

| Case | Term | Expected |
|---|---|---|
| prefix | `dav` | Betty Davis, Harold Davis (+ test-only "Davidson"); not "McDavid" |
| case-insensitive | `DAVIS`, `davis` | same as `Davis` |
| trimmed | `  dav ` | same as `dav` |
| not at start | `vis` | `[]` |
| literal wildcards | `%`, `_` | only names starting with those characters; `[]` on seed data |
| no match | `Zzzz` | `[]` |
| absent / empty / blank | – , `""`, `"   "` | all 10 seed owners, same as before |
| too long | 31 chars | `400` |
| max length | 30 chars | `200` |

## 2. Manual API check (optional)

Run customers-service alone with the default HSQLDB data (it tolerates a missing Config Server via
`optional:configserver:`; disable Eureka if it is not running):

```bash
./mvnw -pl spring-petclinic-customers-service spring-boot:run \
  -Dspring-boot.run.arguments="--server.port=8081 --eureka.client.enabled=false"

curl -s 'http://localhost:8081/owners?lastName=dav'    # 2 owners, both Davis
curl -s 'http://localhost:8081/owners?lastName=VIS'    # []
curl -s 'http://localhost:8081/owners?lastName=%25'    # []
curl -s -o /dev/null -w '%{http_code}\n' \
  "http://localhost:8081/owners?lastName=$(printf 'a%.0s' {1..31})"   # 400
```

> If the service's port/datasource are not set locally (they come from the external config repo),
> pass them as arguments as above. Do not add them to this repo's `application.yml` (Constitution V).

## 3. Manual UI check (full stack)

Start the stack as usual (e.g. `docker compose up` after building images, or run config, discovery,
customers-service and api-gateway locally), then open `http://localhost:8085/owners`
(or the gateway's local port).

1. Screen opens with an empty box and all owners — identical to before (US3-1).
2. Type `dav` — table does **not** change while typing (FR-002).
3. Press Enter — only the Davis owners are shown (US1-1/2, US1-5).
4. Type `DAVIS`, click Search — same result (US1-3).
5. Type `Zzzz`, Search — "No owners found", no rows (US2-1).
6. Type `dav`, Search — message disappears, Davis rows return (US2-2).
7. Clear the box (or type spaces), Search — full list returns (US3-2).
8. Try to type more than 30 characters — the box stops at 30 (FR-010).
9. Search for `dav`, navigate to Veterinarians and back — box empty, full list (FR-011).
10. Browser dev tools → Network: search requests go to `/api/customer/owners?lastName=...`; the
    page URL never contains the term.
11. Stop customers-service and search — the existing "Owner data" load-failure view appears.
