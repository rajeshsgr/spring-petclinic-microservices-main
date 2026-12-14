# Data Model: US-10 Search owners by last name

No schema, entity or DTO changes. This feature only reads existing data.

## Owner (existing, unchanged)

`spring-petclinic-customers-service` — `model/Owner.java`, table `owners`
(`db/hsqldb/schema.sql`, `db/mysql/schema.sql`).

| Field | Column | Type | Notes |
|---|---|---|---|
| id | `id` | Integer, PK identity | |
| firstName | `first_name` | `VARCHAR(30)` | shown in list |
| lastName | `last_name` | `VARCHAR(30)` | **search target**; index `owners_last_name` exists |
| address | `address` | `VARCHAR(255)` | shown in list |
| city | `city` | `VARCHAR(80)` | shown in list |
| telephone | `telephone` | `VARCHAR(12)` | shown in list |
| pets | `pets.owner_id` | `List<Pet>` (EAGER) | serialised in the list response, unchanged |

The JSON returned for a filtered search is the same `List<Owner>` serialisation as the unfiltered
list (FR-007).

## Search term (transient, never stored)

| Property | Rule | Source |
|---|---|---|
| Name | query parameter `lastName` on `GET /owners` | FR-003 |
| Presence | optional; absent, empty or whitespace-only ⇒ no filter (all owners) | FR-003 |
| Normalisation | leading/trailing whitespace trimmed before any check or match | edge cases |
| Length | trimmed length ≤ 30, else `400 Bad Request` | FR-010 |
| Match | `UPPER(last_name) LIKE UPPER(term) || '%'` with `%`, `_` escaped | FR-004/005/006 |
| Persistence | none — not in DB, URL, route, or browser storage | FR-011 |

## Repository addition

`OwnerRepository` (`model/`) gains one derived query method:
`List<Owner> findByLastNameStartingWithIgnoreCase(String lastName)`.

## State transitions (UI only)

```
[opened] --mount--> loading --ok--> list (all owners)
list --Search(blank)--> loading --ok--> list (all owners)
list --Search(term)--> loading --ok, n>0--> list (matches)
                               --ok, n=0--> "No owners found"
                               --400-----> previous list + inline "30 characters" message
                               --other error--> existing load-failure view
"No owners found" --Search(matching term)--> list (matches), message cleared
any --navigate away & back--> [opened] (term reset)
```
