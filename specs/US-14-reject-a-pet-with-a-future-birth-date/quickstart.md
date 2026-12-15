# Quickstart: validating US-14

## Prerequisites

- Java 17+, repo root as working directory. No MySQL, Config Server or Eureka needed for tests.

## 1. Automated verification (the gate)

```bash
./mvnw -B verify -pl spring-petclinic-customers-service -am
```

Expected: `BUILD SUCCESS`; all existing tests pass, and `PetResourceTest` contains passing tests for:

| Scenario | Expected |
|---|---|
| Create, birth date in the future | 400, `$.detail` = `Birth date cannot be in the future`, `save` never called |
| Update, birth date in the future | 400, same message, `save` never called, pet birth date unchanged |
| Create, birth date today / past | 201, pet returned as before |
| Update, birth date today / past | 204, pet saved as before |

Run only the pet tests while iterating:

```bash
./mvnw -B test -pl spring-petclinic-customers-service -am -Dtest=PetResourceTest -Dsurefire.failIfNoSpecifiedTests=false
```

## 2. Manual check (optional, running service)

Start customers-service (e.g. via docker-compose or locally) and use its port (8081 in docker-compose).
Replace `<tomorrow>` / `<today>` with real dates.

```bash
# Future date → 400 with the message (see contracts/pets-api.md)
curl -i -X POST localhost:8081/owners/1/pets -H 'Content-Type: application/json' \
  -d '{"name":"Future","typeId":1,"birthDate":"<tomorrow>"}'

# Owner 1's pets are unchanged
curl -s localhost:8081/owners/1

# Today → 201 as before
curl -i -X POST localhost:8081/owners/1/pets -H 'Content-Type: application/json' \
  -d '{"name":"Newborn","typeId":1,"birthDate":"<today>"}'

# Update to future → 400; reading the pet shows the old birth date
curl -i -X PUT localhost:8081/owners/1/pets/1 -H 'Content-Type: application/json' \
  -d '{"name":"Leo","typeId":1,"birthDate":"<tomorrow>"}'
curl -s localhost:8081/owners/1/pets/1
```

Rule and response shape: see [data-model.md](data-model.md) (BD-1) and [contracts/pets-api.md](contracts/pets-api.md).
