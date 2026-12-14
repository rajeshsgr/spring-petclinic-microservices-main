# Contract: Owners list screen (api-gateway hosted UI)

File: `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js`
(route `/owners` — unchanged).

## Elements

| Element | Contract |
|---|---|
| Search box | `<input id="owner-query">`, label "Last name", `maxlength="30"`, bound to component state only |
| Search button | `<button type="submit">Search</button>` inside the same `<form>` |
| Form submit | `@submit.prevent="search"`; fired by the button **and** by Enter in the box (FR-002) |
| Typing | does **not** trigger a request or filter the table |
| Owners table | columns and row rendering identical to today (Name link, Address, City, Telephone, Pets) |
| Empty result | table body shows a single row/message with the exact text `No owners found` (FR-009) |
| Over-long term (400) | short inline message near the box; previous table contents kept |
| Other request failure | existing `<load-failure resource="Owner data">` view, as today |

## Requests issued

| Trimmed term | Request |
|---|---|
| blank | `GET /api/customer/owners` |
| non-blank | `GET /api/customer/owners?lastName=<encodeURIComponent(term)>` |

## Non-behaviour

- The term is not written to the URL/route, `localStorage` or `sessionStorage` (FR-011).
- On re-entering the screen the box is empty and the full list is loaded (same as first open).
- Only one request is in flight; a new search aborts the previous one (existing `useRequest`
  behaviour).
