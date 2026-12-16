# Quickstart: validate US-15 (pet name rules)

Expected behavior is defined in [contracts/pets-api.md](contracts/pets-api.md) and the rules in
[data-model.md](data-model.md).

## Prerequisites

- Java 17+, run from the repository root (Maven wrapper `./mvnw`).
- No MySQL, Config Server or Eureka is needed for the automated tests (`test` profile, HSQLDB, mocked
  repositories).

## 1. Automated gate (required)

```bash
./mvnw -B verify -pl spring-petclinic-customers-service -am
```

Expected: `BUILD SUCCESS`, zero failures and zero skipped tests in customers-service. `PetResourceTest`
contains passing cases for at least:

| Scenario | Expected |
|---|---|
| POST, name `""` / `"   "` / null / missing | 400, `detail` = `Pet name must not be blank`, no `save` |
| PUT, name `""` / `"   "` | 400, blank message, no `findById`/`save` (stored pet unchanged) |
| POST, 31-character name | 400, `detail` = `Pet name must be at most 30 characters`, no `save` |
| PUT, 31-character name | 400, length message, no `findById`/`save` |
| POST, exactly 30-character name | 201, name returned exactly as sent |
| POST, 31 spaces | 400, blank message (blank wins) |
| POST, 29 chars + 2 trailing spaces (31) | 400, length message |
| POST, 28 chars + 2 trailing spaces (30) | 201, name stored with the trailing spaces |

All existing tests (including US-14 birth-date tests and owner tests) still pass.

## 2. Optional manual check (running service)

Start customers-service on its own (it falls back to in-memory HSQLDB; Config Server is optional):

```bash
./mvnw -pl spring-petclinic-customers-service spring-boot:run
```

Replace `$PORT` with the port printed at startup, then:

```bash
# Blank name -> 400 "Pet name must not be blank"
curl -i -X POST localhost:$PORT/owners/1/pets -H 'Content-Type: application/json' \
  -d '{"name":"   ","typeId":1,"birthDate":"2020-01-01"}'

# 31 chars -> 400 "Pet name must be at most 30 characters"
curl -i -X POST localhost:$PORT/owners/1/pets -H 'Content-Type: application/json' \
  -d '{"name":"abcdefghijabcdefghijabcdefghijX","typeId":1}'

# 30 chars -> 201
curl -i -X POST localhost:$PORT/owners/1/pets -H 'Content-Type: application/json' \
  -d '{"name":"abcdefghijabcdefghijabcdefghij","typeId":1}'

# Update with blank name -> 400, then read back: name unchanged
curl -i -X PUT localhost:$PORT/owners/1/pets/1 -H 'Content-Type: application/json' \
  -d '{"name":"","typeId":1}'
curl -s localhost:$PORT/owners/1/pets/1
```

Expected: 400 responses have `Content-Type: application/problem+json` and the exact `detail` text.
The final GET returns pet 1 with its original name (`Leo` in the HSQLDB seed data).
