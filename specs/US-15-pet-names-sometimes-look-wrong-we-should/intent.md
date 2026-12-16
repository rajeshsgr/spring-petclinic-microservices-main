# Intent: US-15 Reject pets with blank or overly long names

## Goal
In customers-service, creating or updating a pet must fail with HTTP 400 when the pet name is blank or longer than 30 characters. This keeps owner pages readable and pet data clean. Only the pet name is validated.

## Acceptance criteria
- Given an existing owner, when a pet is created with a blank name (empty or only spaces), then the response is 400 with the message "Pet name must not be blank".
- Given an existing pet, when it is updated with a blank name, then the response is 400 and the stored name is unchanged.
- Given an existing owner, when a pet is created or updated with a 31-character name, then the response is 400 with the message "Pet name must be at most 30 characters".
- Given an existing owner, when a pet is created with a 30-character name, then it is created as it is today.
- All existing customers-service tests still pass.
- New tests cover each case above: blank on create, blank on update (stored name unchanged), 31 characters on create and on update, and 30 characters on create.

## Affected services
- `spring-petclinic-customers-service` only. The relevant code is in the `web/` package (`PetResource`, `PetRequest`) and the `model/` package (`Pet`, `PetRepository`).

## Constraints
- Validate the pet name on both create and update (`/owners/{ownerId}/pets` and `/owners/*/pets/{petId}`).
- Reject invalid input before anything is saved, so a failed update leaves the stored name unchanged.
- Keep the existing package layout: no new service layer, and the repositories stay in `model`.
- Follow the way the service already returns errors, such as `ResourceNotFoundException`. The required message text must be in the 400 response.
- Build and test with `./mvnw -B verify -pl spring-petclinic-customers-service -am`. Tests use the `test` profile with HSQLDB.

## Out of scope
- Owner names and any other pet fields.
- UI changes (the Vue.js frontend in api-gateway).
- Other services, including the api-gateway, visits-service and genai-service.
- Cleaning up or migrating existing pet data.

## Assumptions
- A blank name is null, empty, or whitespace only. If a name is both blank and longer than 30 characters, the blank message wins.
- The length limit counts the name exactly as submitted. It is not trimmed, and a name is not changed when saved.
- A missing or null name is treated as blank and gets the same message.
- The update path uses the same two messages as the create path.
- The error message appears in the 400 response in whatever form the service's current error handling produces. No new error response format is introduced.
- No database schema change is needed.
