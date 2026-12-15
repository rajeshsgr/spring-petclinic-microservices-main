# Data Model: US-12 Blank Owner Search Term Returns All Owners

No persistent data changes. No schema, entity or repository changes.

## Owner (existing, unchanged)

`org.springframework.samples.petclinic.customers.model.Owner` — table `owners`
(owned by customers-service).

| Field | Type | Notes |
|---|---|---|
| id | Integer | PK |
| firstName | String | |
| lastName | String | VARCHAR(30); the field the search matches on |
| address | String | |
| city | String | |
| telephone | String | |
| pets | List&lt;Pet&gt; | serialised in the response |

## Search term (request value, not persisted)

`lastName` query parameter of `GET /owners`, optional `String`.

Classification (applied in `OwnerResource.findAll`, after Servlet URL decoding):

| Raw value | After `trim()` | Class | Result |
|---|---|---|---|
| absent (`null`) | `""` | blank | `findAll()` — all owners |
| `""` | `""` | blank | `findAll()` — all owners |
| whitespace only (`" "`, `"%20"`, `"%20%20%20"`, 40 spaces, tabs) | `""` | blank | `findAll()` — all owners, never 400 |
| text, trimmed length 1–30 (e.g. `"  dav "`) | `"dav"` | non-blank | `findByLastNameStartingWithIgnoreCase(trimmed)` |
| text, trimmed length &gt; 30 | — | non-blank, invalid | 400 Bad Request, repository not called |

Validation rules:
- The length limit (`MAX_LAST_NAME_SEARCH_LENGTH = 30`) applies only to non-blank terms, after trimming (FR-003, FR-004).
- No state transitions.
