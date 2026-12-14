# Contract: Owners list API (customers-service)

`GET /owners` on `customers-service`, reached from the browser through the existing gateway route
as `GET /api/customer/owners` (`StripPrefix=2`, no gateway change).

## Request

| Parameter | In | Required | Type | Constraints |
|---|---|---|---|---|
| `lastName` | query | no | string | trimmed; trimmed length ≤ 30 |

Examples:

```
GET /owners                      -> all owners (unchanged behaviour)
GET /owners?lastName=            -> all owners
GET /owners?lastName=%20%20      -> all owners
GET /owners?lastName=dav         -> owners whose last name starts with "dav", any case
GET /owners?lastName=%20dav%20   -> same as "dav"
GET /owners?lastName=%25         -> owners whose last name starts with a literal "%"
```

## Responses

### 200 OK — `application/json`

JSON array of `Owner`, exactly the shape returned today (FR-007). Empty array when nothing matches.
The example is illustrative; the authoritative shape is whatever the unfiltered `GET /owners`
returns today (nested `pets` serialisation is not changed).

```json
[
  {
    "id": 2,
    "firstName": "Betty",
    "lastName": "Davis",
    "address": "638 Cardinal Ave.",
    "city": "Sun Prairie",
    "telephone": "6085551749",
    "pets": [ { "id": 2, "name": "Basil", "birthDate": "2012-08-06", "type": { "id": 6, "name": "hamster" } } ]
  }
]
```

### 400 Bad Request

Returned when the trimmed `lastName` is longer than 30 characters. Body is Spring's default error
body; clients must rely only on the status code. No repository call is made.

## Guarantees

- No term (absent/empty/blank) ⇒ response identical to the pre-change `GET /owners`.
- Every returned owner satisfies `lower(lastName).startsWith(lower(trim(term)))`; every owner
  satisfying it is returned (SC-002).
- `%` and `_` in the term are literal characters.
- Order: unspecified, same as the unfiltered list (no `ORDER BY` added).
- Other `/owners` operations (`POST`, `GET /{id}`, `PUT /{id}`) are unchanged.
