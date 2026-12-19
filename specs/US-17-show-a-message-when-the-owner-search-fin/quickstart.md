# Quickstart / Validation: US-17 Owner search empty-result message

See [contracts/owners-page-ui.md](./contracts/owners-page-ui.md) for the visibility rules (C1–C9)
and [data-model.md](./data-model.md) for the state.

## Prerequisites

- JDK 17 and the Maven wrapper (`./mvnw`).
- For manual or e2e checks, a running stack with the gateway on `http://localhost:8085`, for
  example `docker compose up` or the services started locally, with the default sample data
  (George Franklin).
- For e2e, Node.js plus the existing `e2e/` dependencies (`cd e2e && npm install`). No new
  packages.

## 1. Build gate (required, FR-009)

```bash
./mvnw -B verify -pl spring-petclinic-api-gateway -am
```

Expected: `BUILD SUCCESS`, with all existing gateway tests passing and none skipped.

## 2. E2E spec is valid (required before approval)

```bash
cd e2e && npx playwright test --list
```

Expected: `owner-search-empty-message.spec.ts` is listed with its tests and there are no
compile errors.

## 3. Manual browser check (against a running stack)

Open `http://localhost:8085/owners`.

| Step | Action | Expected |
|------|--------|----------|
| 1 | Page loads, no search submitted | Owners are listed. "No owners found" is **not** shown (C1). |
| 2 | Last name `Zzzzzz` → Search | "No owners found" is shown and there are no owner rows (C3). |
| 3 | Last name `Qqqqqq` → Search | "No owners found" is still shown (Story 1, scenario 2). |
| 4 | Last name `Franklin` → Search | George Franklin is listed and the message is **not** shown (C4). |
| 5 | `Zzzzzz` → Search, then clear the field → Search | All owners are listed and the message is **not** shown (C5). |
| 6 | Navigate to Home, then back to Find owners | The message is **not** shown (C9). |
| 7 (optional) | Stop customers-service and search | The existing load-failure display appears and the message is **not** shown (C8). |

## 4. E2E run (after merge, against the deployed stack)

```bash
cd e2e
BASE_URL=http://localhost:8085 npx playwright test tests/owner-search-empty-message.spec.ts
```

Expected: all tests pass. They cover the four intent acceptance criteria (steps 1, 2, 4 and 5
above).
