# Quickstart: Validate US-12

## Prerequisites

- Java 17, run from the repository root (Maven wrapper `./mvnw`).
- No MySQL, Config Server or Eureka needed for the automated checks (tests use the `test` profile / mocks).

## 1. Automated validation (required)

```bash
# Blank-term test only
./mvnw -B -pl spring-petclinic-customers-service -am verify \
  -Dtest='OwnerResourceTest#shouldReturnAllOwnersWhenTermIsBlank*' -Dsurefire.failIfNoSpecifiedTests=false

# Full gate (FR-007 / Constitution IV)
./mvnw -B verify -pl spring-petclinic-customers-service -am
```

Expected:
- `shouldReturnAllOwnersWhenTermIsBlank` passes for every case: `%20`, `%20%20%20`, literal spaces, 40 encoded spaces.
- All other `OwnerResourceTest` tests (trim + prefix search, 30/31-char limit, absent/empty term, response fields) still pass unchanged.
- `BUILD SUCCESS`, 0 failures, 0 skipped tests added.

## 2. Manual smoke check (optional)

Start customers-service locally with its usual setup (see `docs/architecture.md` §1/§2), then, with `$BASE` set to its URL:

```bash
curl -s "$BASE/owners"                       | jq length   # N (all owners)
curl -s "$BASE/owners?lastName=%20"          | jq length   # N
curl -s "$BASE/owners?lastName=%20%20%20"    | jq length   # N
curl -s "$BASE/owners?lastName=$(printf '%%20%.0s' {1..40})" | jq length   # N, not 400
curl -s "$BASE/owners?lastName=dav"          | jq '.[].lastName'   # "Davis" only
curl -s -o /dev/null -w '%{http_code}\n' "$BASE/owners?lastName=$(printf 'a%.0s' {1..31})"  # 400
```

See [contracts/owner-search.md](contracts/owner-search.md) for the full behaviour table and
[data-model.md](data-model.md) for term classification.
