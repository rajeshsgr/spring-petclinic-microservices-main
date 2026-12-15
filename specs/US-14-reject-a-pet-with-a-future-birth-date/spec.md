# Feature Specification: Reject a Pet with a Future Birth Date

**Feature Branch**: `feature/US-14-reject-a-pet-with-a-future-birth-date`

**Created**: 2026-12-15

**Status**: Draft

**Input**: User description: "US-14 Reject a pet with a future birth date — In customers-service, reject pet create and update requests whose birth date is later than today. Return HTTP 400 with the message 'Birth date cannot be in the future'. Store nothing when a request is rejected." (full intent in `intent.md`)

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Registering a new pet with a future birth date is refused (Priority: P1)

A receptionist adds a new pet for an owner and, by mistake, enters a birth date that has not happened yet (for example, a typo in the year). The clinic system refuses the request, tells the caller "Birth date cannot be in the future", and does not add the pet to the owner's records.

**Why this priority**: A pet cannot be born in the future. Accepting such a date puts impossible data into the clinic records, which then affects age-based care decisions and reports. Stopping bad data at creation time is the most valuable part of the story.

**Independent Test**: Submit a new-pet request for an existing owner with a birth date of tomorrow. Confirm the request is refused as a bad request, the response carries the message "Birth date cannot be in the future", and the owner's pet list is unchanged.

**Acceptance Scenarios**:

1. **Given** an existing owner, **When** a new pet is submitted with a birth date later than today, **Then** the request is rejected as a bad request (HTTP 400) with the message "Birth date cannot be in the future".
2. **Given** an existing owner, **When** a new pet with a future birth date is rejected, **Then** no pet is stored and the owner's pets are exactly as before.

---

### User Story 2 - Changing an existing pet's birth date to the future is refused (Priority: P1)

A receptionist edits an existing pet and changes its birth date to a date that has not happened yet. The system refuses the change with the same message, and the pet keeps its previous details, including its old birth date.

**Why this priority**: Without this, the rule from Story 1 could be bypassed by creating a pet with a valid date and then editing it. The two paths must enforce the same rule.

**Independent Test**: Submit an update for an existing pet with a birth date of tomorrow. Confirm the request is refused as a bad request with the message "Birth date cannot be in the future", and that reading the pet afterwards shows its original birth date.

**Acceptance Scenarios**:

1. **Given** an existing pet, **When** an update is submitted with a birth date later than today, **Then** the request is rejected as a bad request (HTTP 400) with the message "Birth date cannot be in the future".
2. **Given** an existing pet, **When** an update with a future birth date is rejected, **Then** nothing about the pet is changed and it keeps its old birth date.

---

### User Story 3 - Today's and past birth dates keep working as before (Priority: P2)

A receptionist registers a pet born today (for example, a newborn brought in on its birth day) or any earlier date, or edits a pet to such a date. The request succeeds exactly as it did before this change.

**Why this priority**: The new rule must not break the normal, everyday flow. It is P2 only because it describes existing behaviour that must be preserved rather than new value.

**Independent Test**: Create a pet with today's date and another with a past date, and update an existing pet to today's date and to a past date. Each request succeeds with the same response and stored result as before the change.

**Acceptance Scenarios**:

1. **Given** an existing owner, **When** a new pet is submitted with today's date as its birth date, **Then** the pet is created exactly as before.
2. **Given** an existing owner, **When** a new pet is submitted with a past birth date, **Then** the pet is created exactly as before.
3. **Given** an existing pet, **When** an update is submitted with today's date or a past date as its birth date, **Then** the pet is updated exactly as before.

---

### Edge Cases

- **Birth date exactly today**: Valid. "Later than today" means strictly after today's date; today itself is accepted.
- **Birth date tomorrow**: The smallest future value; must be rejected.
- **Birth date far in the future** (for example, years ahead): Rejected with the same message.
- **Missing birth date**: Handled exactly as it is today. This story does not add, remove or change any behaviour for a missing birth date.
- **Future birth date combined with other problems** (for example, an unknown owner or unknown pet): This story does not change how those other problems are reported; it only guarantees that a future birth date never results in anything being stored.
- **Midnight / time zone boundary**: "Today" is the current date of the server running the customers service, in its default time zone. A caller in a different time zone may see a date that is "today" for them treated as future (or vice versa) around midnight; this is accepted behaviour.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The system MUST reject a request to create a pet when the pet's birth date is later than today's date.
- **FR-002**: The system MUST reject a request to update a pet when the new birth date is later than today's date.
- **FR-003**: A rejected request MUST be answered as a bad request (HTTP 400) and the response MUST include the message "Birth date cannot be in the future".
- **FR-004**: When a request is rejected under FR-001 or FR-002, the system MUST NOT store or change any pet data; the check MUST happen before anything is saved.
- **FR-005**: A birth date equal to today's date MUST be accepted.
- **FR-006**: Create and update requests with today's date or a past birth date MUST behave exactly as they did before this change (same responses, same stored data).
- **FR-007**: Create and update MUST apply the same single rule, so the two paths cannot give different answers for the same birth date.
- **FR-008**: The handling of a missing birth date MUST remain unchanged.
- **FR-009**: "Today" MUST be determined from the server's current date in its default time zone.
- **FR-010**: Automated tests MUST cover: create with a future date (rejected, nothing stored), update with a future date (rejected, pet unchanged), create with today's or a past date (succeeds), and update with today's or a past date (succeeds). They MUST be added alongside the existing pet endpoint tests, in the same style.
- **FR-011**: All existing customers-service tests MUST still pass.

### Key Entities

- **Pet**: An animal belonging to an owner. Relevant attributes: name, type, birth date, and the owner it belongs to. Only the birth date is subject to the new rule; no other attribute is validated by this story.
- **Owner**: The person a pet belongs to. Not changed by this story; it is only the context in which pets are created.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of create and update requests with a birth date later than today are refused with the message "Birth date cannot be in the future".
- **SC-002**: 0 pets are stored or changed as a result of a refused request (verified by checking stored data after each refused request).
- **SC-003**: 100% of create and update requests with today's date or a past birth date succeed with the same result as before the change.
- **SC-004**: All pre-existing customers-service automated tests pass unchanged, and the four new scenarios (create/update × future/not-future) are covered by automated tests.

## Assumptions

- "Today" is the current date on the server running the customers service, in its default time zone; a birth date equal to today is valid.
- The format of the error response body is not prescribed; it follows the existing error handling of the customers service, provided the message "Birth date cannot be in the future" is visible in the response.
- Only the customers service is changed. The web front end, other services and the database structure are out of scope.
- No other pet fields gain new validation in this story.
- The existing project conventions apply: the request handlers work directly with stored data, and no new intermediate layer is introduced.
- Build and test verification uses the project's standard single-module command for the customers service (`./mvnw -B verify -pl spring-petclinic-customers-service -am`).
