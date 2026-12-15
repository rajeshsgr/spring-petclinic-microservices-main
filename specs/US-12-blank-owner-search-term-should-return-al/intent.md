# Intent: US-12 Blank owner search term should return all owners

## Goal
As a receptionist, I want an owner search term made only of spaces to list all owners, so that an empty-looking search never hides owners from me. Change the owner search in `OwnerResource` (customers-service) so that a blank term behaves like no filter.

## Acceptance criteria
- A search term made only of spaces returns all owners. This includes URL-encoded spaces (`%20`, one or several).
- A non-blank term still returns only owners whose last name starts with it, ignoring case. This behaviour must not change.
- The test `OwnerResourceTest.shouldReturnAllOwnersWhenTermIsBlank` passes.
- `./mvnw -pl spring-petclinic-customers-service -am verify` passes.

## Affected services
- `spring-petclinic-customers-service` only. The change is in the owner search in `OwnerResource` (package `org.springframework.samples.petclinic.customers.web`). It may also touch `OwnerRepository` in `customers/model`, if needed.

## Constraints
- Controllers call the Spring Data JPA repositories directly. There is no service layer, so do not add one.
- Do not change the existing request path, parameter name or response shape of the owner search.
- Data-service tests use the `test` profile with in-memory HSQLDB.
- Follow the existing package layout and code style.

## Out of scope
- Any other service, including the api-gateway and genai-service.
- The UI (Vue.js frontend).
- Changes to the search matching rules for non-blank terms, such as contains-search or trimming a term that has non-space characters.

## Assumptions
- The owner search endpoint already exists in `OwnerResource`. The coding agent will read the code to find its exact path and parameter name.
- "Blank" means null, empty or whitespace-only after URL decoding. The existing handling of a missing or empty term is kept. It should already return all owners, and the blank case must match it.
- If `OwnerResourceTest.shouldReturnAllOwnersWhenTermIsBlank` does not exist yet, create it in the customers-service tests. It should cover a spaces-only term and a `%20` term.
