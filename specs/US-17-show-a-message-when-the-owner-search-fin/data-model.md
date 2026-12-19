# Data Model: US-17 Owner search empty-result message

No persistent data, server entities or API payloads change. The only model is the client-side
state of the `OwnersPage` Vue component.

## Entity: Owner search state (UI only, component-local)

| Field | Type | Origin | Notes |
|-------|------|--------|-------|
| `query` | `string` | existing | Bound to the "Last name" input. |
| `submittedTerm` | `string` | existing | `query.trim()` at submit time. Builds the request URL. |
| `owners` | `Owner[]` | existing | Last successful result. Not changed on a 400. |
| `searchError` | `string` | existing | `'Search term must be 30 characters or fewer.'` on a 400, otherwise `''`. Reset at the start of each load. |
| `loading` / `failed` / `failure` | `boolean` / `boolean` / `Error\|null` | existing (`useRequest`) | Request lifecycle. |
| **`searchPerformed`** | `boolean` | **new** | `false` on mount. Set to `true` by `search()`, including for an empty or whitespace-only term. Never set back to `false` while the component is alive. |
| **`showNoOwnersMessage`** | `boolean` (computed) | **new, derived** | `searchPerformed && !loading && !failed && !searchError && owners.length === 0` |

`Owner` (read-only, from `GET /api/customer/owners[?lastName=]`): `id`, `firstName`, `lastName`,
`address`, `city`, `telephone`, `pets[] { name, … }`. This is unchanged.

## Validation rules

- The search term limit (30 characters, `maxlength` plus the server 400) is unchanged.
- The message text must be exactly `No owners found`.

## State transitions

```text
            mount (initial load, search() NOT called)
                     │
                     ▼
   ┌──────────── NOT_SEARCHED ────────────┐   message hidden in all sub-states
   │   (loading → loaded | failed)         │
   └───────────────┬──────────────────────┘
                   │ user submits form (any term, incl. empty)
                   ▼
              SEARCH_LOADING                  message hidden (FR-005)
         ┌─────────┼─────────────┬──────────────┐
         ▼         ▼             ▼              ▼
   RESULTS(>0)  RESULTS(0)    REJECTED(400)   FAILED
   hidden       SHOWN         hidden          hidden
   (FR-002)     (FR-001/004)  (FR-006)        (FR-006)
         └─────────┴─────────────┴──────────────┘
                   │ user submits again → SEARCH_LOADING
                   │ user leaves route → component destroyed → next visit starts in NOT_SEARCHED
```
