# Intent: US-14 Reject a pet with a future birth date

## Goal
In customers-service, reject pet create and update requests whose birth date is later than today. Return HTTP 400 with the message "Birth date cannot be in the future". Store nothing when a request is rejected.

## Acceptance criteria
- `POST /owners/{ownerId}/pets` with a future birth date returns 400 with the message "Birth date cannot be in the future". No pet is stored.
- `PUT /owners/*/pets/{petId}` with a future birth date returns 400 with the same message. The pet keeps its old birth date.
- Creating or updating a pet with today's date succeeds, with the same behaviour as before.
- Creating or updating a pet with a past date succeeds, with the same behaviour as before.
- Existing customers-service tests still pass.
- Unit tests are added to the existing PetResource test class, in the same style as the tests already there. They cover the four cases above: create and update with a future date, and create and update with today's or a past date.

## Affected services
- `spring-petclinic-customers-service` only. The package is `org.springframework.samples.petclinic.customers.web`.
  - `PetResource` and its request handling (`PetRequest`).

## Constraints
- Run the check before any save call, in both the create and update paths. A rejected request must not reach the repository `save`.
- Follow the existing layout and conventions: controllers (`*Resource`) call repositories directly, and there is no service layer. Do not add one.
- Do not change the database schema.
- Build and test with `./mvnw -B verify -pl spring-petclinic-customers-service -am`.

## Out of scope
- UI changes (the Vue.js frontend in api-gateway).
- Other services.
- Database schema changes.
- Validating any other pet fields.

## Assumptions
- "Today" is the current date from the server clock in the JVM default time zone. A birth date equal to today is valid.
- The 400 response must include the message "Birth date cannot be in the future". The body format is not specified, so use whatever mechanism fits the existing error handling in customers-service. For example, throw a `ResponseStatusException(HttpStatus.BAD_REQUEST, "...")`, or use bean validation with a custom constraint. If the message is not surfaced in the body by default, make sure it is.
- The same rule is applied to create and update through one shared check, so the two paths cannot diverge.
- A missing (null) birth date is handled exactly as it is today. This story does not change it.
