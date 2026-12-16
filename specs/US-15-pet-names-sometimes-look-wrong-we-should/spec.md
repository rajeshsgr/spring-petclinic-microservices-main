# Feature Specification: Reject Pets with Blank or Overly Long Names

**Feature Branch**: `feature/US-15-pet-names-sometimes-look-wrong-we-should`

**Created**: 2026-12-16

**Status**: Draft

**Input**: User description: "US-15 Reject pets with blank or overly long names — In customers-service, creating or updating a pet must fail with HTTP 400 when the pet name is blank or longer than 30 characters, with the messages 'Pet name must not be blank' and 'Pet name must be at most 30 characters'. Reject before anything is saved. Only the pet name is validated." (full intent in `intent.md`)

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Registering a pet without a name is refused (Priority: P1)

A receptionist adds a new pet for an owner but leaves the name empty, or types only spaces. The clinic system refuses the request, tells the caller "Pet name must not be blank", and does not add the pet to the owner's records.

**Why this priority**: A pet with no visible name shows up as an empty row on the owner's page and cannot be identified by staff. Stopping nameless pets at creation is the most valuable part of the story.

**Independent Test**: For an existing owner, submit a new-pet request with an empty name, then one with a name of only spaces, then one with no name at all. Each is refused as a bad request carrying "Pet name must not be blank", and the owner's pet list is unchanged.

**Acceptance Scenarios**:

1. **Given** an existing owner, **When** a pet is created with an empty name, **Then** the request is refused as a bad request (400) with the message "Pet name must not be blank" and no pet is added.
2. **Given** an existing owner, **When** a pet is created with a name made only of spaces, **Then** the request is refused as a bad request (400) with the message "Pet name must not be blank" and no pet is added.
3. **Given** an existing owner, **When** a pet is created with the name missing or null, **Then** the request is refused as a bad request (400) with the message "Pet name must not be blank" and no pet is added.

---

### User Story 2 - Clearing an existing pet's name is refused (Priority: P1)

A receptionist edits an existing pet and accidentally clears its name (or replaces it with spaces). The clinic system refuses the change with "Pet name must not be blank" and the pet keeps the name it had before.

**Why this priority**: Updates are the other way blank names get into the records. A failed update that still partially saved data would be worse than no validation, so the stored name must stay untouched.

**Independent Test**: Take an existing pet, submit an update with a blank name, confirm the request is refused with "Pet name must not be blank", then read the pet back and confirm its name is exactly what it was before.

**Acceptance Scenarios**:

1. **Given** an existing pet, **When** it is updated with an empty or whitespace-only name, **Then** the request is refused as a bad request (400) with the message "Pet name must not be blank".
2. **Given** an existing pet whose update was refused for a blank name, **When** the pet is read back, **Then** its stored name (and every other stored field) is unchanged.

---

### User Story 3 - Names longer than 30 characters are refused (Priority: P2)

A receptionist enters a very long pet name (for example, pastes a note into the name field). The clinic system refuses the create or update with "Pet name must be at most 30 characters". Names of up to 30 characters keep working exactly as today.

**Why this priority**: Overly long names break the layout of owner pages and usually signal data-entry mistakes. It matters, but less than blank names, which make a pet unidentifiable.

**Independent Test**: For an existing owner, create a pet with a 31-character name (refused with the length message) and with a 30-character name (created as today). Then update an existing pet with a 31-character name (refused with the length message, stored name unchanged).

**Acceptance Scenarios**:

1. **Given** an existing owner, **When** a pet is created with a 31-character name, **Then** the request is refused as a bad request (400) with the message "Pet name must be at most 30 characters" and no pet is added.
2. **Given** an existing pet, **When** it is updated with a 31-character name, **Then** the request is refused as a bad request (400) with the message "Pet name must be at most 30 characters" and the stored name is unchanged.
3. **Given** an existing owner, **When** a pet is created with a name of exactly 30 characters, **Then** the pet is created exactly as it is today, with the name stored as submitted.

---

### Edge Cases

- **Blank and too long at once** (e.g., 31 or more spaces): the blank rule wins — the response is 400 with "Pet name must not be blank".
- **Leading/trailing spaces on a non-blank name**: the name is counted exactly as submitted, spaces included. A 29-character name with two trailing spaces (31 total) is refused with the length message; a 28-character name with two trailing spaces (30 total) is accepted and stored unchanged.
- **Name missing from the request or explicitly null**: treated as blank; same message as an empty name.
- **Valid name, other problems in the request** (e.g., unknown owner on create, unknown pet on update): existing behavior for those problems is unchanged.
- **Invalid name together with another invalid field** (e.g., a future birth date from US-14): the request is refused with 400 and nothing is saved; this story does not define which of the two messages is reported.
- **Existing pets already stored with blank or long names**: they are not touched or migrated; they are only subject to the rules the next time someone updates them.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The system MUST refuse a pet create request whose name is missing, null, empty, or made only of whitespace, responding with a bad-request (400) status and the message "Pet name must not be blank".
- **FR-002**: The system MUST refuse a pet update request whose name is missing, null, empty, or made only of whitespace, responding with a bad-request (400) status and the message "Pet name must not be blank".
- **FR-003**: The system MUST refuse a pet create or update request whose name is longer than 30 characters, responding with a bad-request (400) status and the message "Pet name must be at most 30 characters".
- **FR-004**: When a name is both blank and longer than 30 characters, the system MUST report "Pet name must not be blank".
- **FR-005**: The 30-character limit MUST be applied to the name exactly as submitted, without trimming; accepted names MUST be stored exactly as submitted (no trimming or other changes).
- **FR-006**: A refused create MUST NOT add any pet; a refused update MUST NOT change any stored field of the pet, including its name.
- **FR-007**: Requests with a non-blank name of 1 to 30 characters MUST behave exactly as they do today.
- **FR-008**: The 400 response MUST contain the required message text, delivered in the same form the service already uses for its other error responses; no new error response format is introduced.
- **FR-009**: Only the pet name is validated by this feature; owner names and other pet fields keep their current rules.
- **FR-010**: Automated tests MUST cover: blank name on create, blank name on update (with the stored name verified unchanged), 31-character name on create, 31-character name on update, and 30-character name on create. All existing customers-service tests MUST continue to pass.

### Key Entities

- **Pet**: An animal belonging to an owner, with a name, birth date and type. This feature constrains only the name: it must be non-blank and at most 30 characters on create and update.
- **Owner**: The person a pet belongs to. Unchanged by this feature; used only as the parent of created pets.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of pet create and update requests with a blank or missing name are refused with "Pet name must not be blank", and none of them results in a stored pet or changed pet data.
- **SC-002**: 100% of pet create and update requests with a name longer than 30 characters are refused with "Pet name must be at most 30 characters", and none of them results in a stored pet or changed pet data.
- **SC-003**: 100% of pet create and update requests with a valid name (1–30 characters, not blank) succeed exactly as before this change.
- **SC-004**: After release, no newly created or updated pet appears on an owner's page with an empty name or a name longer than 30 characters.
- **SC-005**: The full existing customers-service test suite passes with zero failures, alongside the five new test cases listed in FR-010.

## Assumptions

- Scope is limited to the customers-service; the frontend, api-gateway, visits-service and genai-service are unchanged.
- "Blank" means null, missing, empty, or whitespace-only. "Character" means a character of the submitted name as received, with no trimming.
- The update path uses the same two messages as the create path.
- Validation happens before anything is saved, so a refused update leaves the stored pet exactly as it was.
- No database schema change is needed and existing pet data is not cleaned up or migrated.
- The existing service structure is kept: no new layers or packages are introduced.
- Interaction with other field validations (e.g., US-14 future birth date) is out of scope beyond "refuse with 400 and save nothing".
