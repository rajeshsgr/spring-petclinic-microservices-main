# Intent: US-10 Search owners by last name on the owners list

## Goal
A clinic receptionist can type a last-name prefix into a search box on the owners list screen and press Search, so only matching owners are shown. This avoids scrolling through every owner. The change touches the owners list UI (hosted by api-gateway) and the owners API in customers-service.

## Acceptance criteria
- With owners present, typing "Davis" and pressing Search lists only owners whose last name matches.
- Matching is case-insensitive and anchored at the start of the last name: "dav" finds Davis and Davidson, but not an owner whose last name merely contains "dav" later in the name.
- When nothing matches, the list shows the message "No owners found".
- With an empty search box, the full owners list is shown exactly as today.
- The list still shows first name, last name, city and telephone per owner, unchanged.
- The search request returns within 1 second for up to 1,000 owners.
- Existing behaviour of `GET /owners` without the new parameter is unchanged.
- Tests cover: prefix match, case-insensitivity, no match, empty/absent parameter (customers-service repository or resource tests with the HSQLDB `test` profile).

## Affected services
- `spring-petclinic-customers-service`: `OwnerResource` (`GET /owners`) gets an optional `lastName` query parameter. `OwnerRepository` (in `model/`) gets a case-insensitive "last name starts with" query. Resources call repositories directly, so no service layer is added.
- `spring-petclinic-api-gateway`: the owners list screen in `src/main/resources/static` gets a search box, a Search button and the "No owners found" message. It calls `/api/customer/owners?lastName=...`, which the existing route already forwards (`StripPrefix=2`) to customers-service `/owners`. No gateway route change is expected.

## Constraints
- Follow the existing package layout: controllers `*Resource` in `web/`, repositories next to entities in `model/`.
- Do not change the response shape of `GET /owners`.
- Do not edit external service configuration. It lives in the separate config repo.
- Build and test per module: `./mvnw -B verify -pl <module> -am`.
- Performance target: 1 s for up to 1,000 owners. A simple indexed or prefix query is enough.

## Out of scope
- Searching by first name, pet name or city.
- Changes to the owner details or edit screens.
- Pagination of results.

## Assumptions
- The API contract is an optional query parameter `lastName` on `GET /owners`. Absent or blank returns all owners.
- The search term is trimmed of leading and trailing whitespace before matching.
- LIKE wildcard characters (`%`, `_`) typed by the user are treated literally, not as wildcards.
- The search runs only when Search is pressed (button or Enter in the box), not on each keystroke.
- The search term is not persisted in the URL or across navigation.
- No schema change is needed. Adding an index on `owners.last_name` is optional and only worth doing if it is cheap in the existing `schema.sql` scripts.
