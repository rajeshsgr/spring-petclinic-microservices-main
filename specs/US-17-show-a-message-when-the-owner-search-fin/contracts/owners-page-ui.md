# UI Contract: Owners page (`/owners`) empty-result message

This feature changes no HTTP API. The back-end contract stays exactly the same:
`GET /api/customer/owners` and `GET /api/customer/owners?lastName={term}` (routed by the gateway
to customers-service), returning `200` with an owner array or `400` for a term that is too long.

This document is the user-visible contract that the e2e tests check.

## Elements (stable locators)

| Element | Locator | Existing? |
|---------|---------|-----------|
| Search input | `getByLabel("Last name")` | yes |
| Search button | `getByRole("button", { name: "Search" })` | yes |
| Owner row link | `getByRole("link", { name: "<First> <Last>" })` | yes |
| Empty-result message | `getByText("No owners found", { exact: true })`, a table cell in the results table | text exists; **visibility rule changes** |
| Validation message | `getByText("Search term must be 30 characters or fewer.")` | yes, unchanged |
| Load failure | existing `<load-failure resource="Owner data">` | yes, unchanged |

## Visibility rules for "No owners found"

| # | Situation | Message |
|---|-----------|---------|
| C1 | Page opened or reloaded, no search submitted (whatever the list contains) | **hidden** |
| C2 | Search submitted, still loading | **hidden** (spinner shown) |
| C3 | Search submitted, finished, 0 owners (e.g. `Zzzzzz`) | **visible**, no owner rows |
| C4 | Search submitted, finished, ≥1 owner (e.g. `Franklin`) | **hidden** |
| C5 | Empty or whitespace search submitted, finished, ≥1 owner | **hidden** (all owners listed) |
| C6 | Empty search submitted, finished, 0 owners in the system | **visible** |
| C7 | Search rejected with 400 | **hidden**, and the validation message is shown |
| C8 | Owner request failed (network / 5xx) | **hidden**, and the existing load-failure display is shown |
| C9 | Navigate away and back to `/owners` | back to C1 |

## Unchanged

The request URL format, the trimming of the term, the columns (Name, Address, City, Telephone,
Pets), the owner-details links and the pet name list.
