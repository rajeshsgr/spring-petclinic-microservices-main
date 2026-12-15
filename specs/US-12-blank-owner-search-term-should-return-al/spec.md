# Feature Specification: Blank Owner Search Term Returns All Owners

**Feature Branch**: `feature/US-12-blank-owner-search-term-should-return-al`

**Created**: 2026-12-14

**Status**: Draft

**Input**: User description: "US-12 Blank owner search term should return all owners — As a receptionist, I want an owner search term made only of spaces to list all owners, so that an empty-looking search never hides owners from me. A blank term behaves like no filter; non-blank prefix matching (case-insensitive, by last name) must not change." (full intent in `intent.md`)

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Spaces-only search lists every owner (Priority: P1)

A receptionist opens the owner search and, by accident or on purpose, submits a search term that contains only spaces (for example, after clearing the box but leaving whitespace behind). The term looks empty on screen, so the receptionist expects to see the full owner list — exactly what they would see if they had typed nothing at all.

**Why this priority**: This is the whole point of the story. A search that looks empty but silently returns no owners (or a filtered subset) hides clients from front-desk staff and can make them believe an owner is not registered.

**Independent Test**: Search owners with a term of one space, and separately with several spaces (sent both as literal spaces and as URL-encoded `%20` sequences). Compare each result with the result of a search with no term. They must be identical.

**Acceptance Scenarios**:

1. **Given** the clinic has several registered owners, **When** the receptionist searches with a term of a single space, **Then** every registered owner is returned, the same as a search with no term.
2. **Given** the clinic has several registered owners, **When** the receptionist searches with a term of several spaces, **Then** every registered owner is returned.
3. **Given** the clinic has several registered owners, **When** the search request carries the term as URL-encoded spaces (`%20` or `%20%20%20`), **Then** every registered owner is returned.
4. **Given** a spaces-only term, **When** the search runs, **Then** it is never treated as an over-length term or rejected as invalid, regardless of how many spaces it holds.

---

### User Story 2 - Missing and empty terms keep listing every owner (Priority: P2)

A receptionist opens the owner list without typing any term, or submits an empty search box. They continue to see all owners, exactly as today.

**Why this priority**: This is existing behaviour that the blank case must match. It guards against a regression while the blank-term handling is put in place.

**Independent Test**: Request the owner list with the term absent and with an empty term. Both return the full owner list.

**Acceptance Scenarios**:

1. **Given** registered owners exist, **When** the search is made with no term, **Then** all owners are returned.
2. **Given** registered owners exist, **When** the search is made with an empty term, **Then** all owners are returned.

---

### User Story 3 - Non-blank search behaves exactly as before (Priority: P2)

A receptionist types part of an owner's last name (for example, "dav"). They still get only the owners whose last name starts with that text, ignoring upper/lower case. Nothing about how non-blank terms are matched, limited or validated changes.

**Why this priority**: The story must not alter existing search rules. This is a non-regression guard, not new behaviour.

**Independent Test**: Search with "dav", "DAV" and a term with surrounding spaces such as "  dav ". Confirm the results and the validation outcomes are the same as before the change.

**Acceptance Scenarios**:

1. **Given** owners "Davis" and "Franklin" exist, **When** the receptionist searches "dav", **Then** only "Davis" is returned.
2. **Given** owners "Davis" and "Franklin" exist, **When** the receptionist searches "DAV", **Then** only "Davis" is returned (case is ignored).
3. **Given** the existing search rules for non-blank terms (prefix match, current handling of surrounding spaces, current maximum length), **When** any non-blank term is searched, **Then** the outcome is identical to the outcome before this change.

---

### Edge Cases

- **Single encoded space** (`%20`): treated as blank and returns all owners.
- **Many spaces, more than the maximum allowed term length** (for example, 40 spaces): treated as blank and returns all owners. It is not rejected as too long.
- **Mixed literal and encoded spaces**: once decoded, the term is only spaces, so it is blank and returns all owners.
- **Other whitespace characters** (tabs, line breaks): handled the same way as spaces if the existing blank check already treats them as whitespace. This story does not require new handling for them.
- **Spaces around real text** (for example, "  dav "): not blank. It follows the existing non-blank rules unchanged.
- **No owners registered**: a blank term returns an empty list, the same as a search with no term.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The owner search MUST treat a term that is missing, empty, or made up only of whitespace after URL decoding as "no filter".
- **FR-002**: A "no filter" search MUST return every registered owner, with exactly the same result as a search with no term.
- **FR-003**: A blank term MUST NOT be checked against the maximum term length, and MUST NOT produce a validation error, however many spaces it holds.
- **FR-004**: For a non-blank term, the owner search MUST keep returning only owners whose last name starts with the term, ignoring case, with existing handling of surrounding spaces and the existing maximum length unchanged.
- **FR-005**: The owner search request path, the name of the search parameter, and the shape of each returned owner record MUST stay exactly as they are today.
- **FR-006**: An automated test named `shouldReturnAllOwnersWhenTermIsBlank` in the customers-service owner web tests MUST check that a spaces-only term returns all owners without applying a filter. It MUST cover both a URL-encoded term (`%20`, single and repeated) and a term of literal spaces.
- **FR-007**: The customers-service build and its full test suite MUST pass.

### Key Entities

- **Owner**: A registered pet owner (first name, last name, address, city, telephone, pets). This feature changes no owner data. It only changes which owners a blank search returns.
- **Search term**: The optional text the receptionist enters to narrow the owner list by last-name prefix. It is classified as either *blank* (missing, empty or whitespace-only after decoding, so no filter) or *non-blank* (filter by prefix, as today).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In 100% of searches whose term has only spaces (1 to at least 40 spaces, literal or URL-encoded), the result matches the full owner list with no owners missing.
- **SC-002**: 0 spaces-only searches are rejected as invalid or too long.
- **SC-003**: 100% of the existing non-blank search checks (prefix match, case-insensitivity, length limit, response fields) give the same outcomes as before the change.
- **SC-004**: The blank-term test, including both its spaces-only and encoded-space variants, passes, and the customers-service build finishes with zero failing tests.

## Assumptions

- The receptionist is the main user. The behaviour is the same for any caller of the owner search.
- The owner search already exists in the customers-service, with an optional last-name term. A survey of the current code shows that missing, empty and blank terms already lead to the full owner list, and that a test named `shouldReturnAllOwnersWhenTermIsBlank` already exists but only covers the `%20%20%20` form. This work is therefore expected to confirm the behaviour and widen the test coverage (a single `%20` and literal spaces), with production changes only where they are needed to meet the requirements.
- "Blank" means null, empty, or whitespace-only after URL decoding, which is the same rule already used for missing and empty terms.
- The existing handling of non-blank terms (including how leading and trailing spaces around real text are treated today) is kept as it is. This story neither adds nor removes trimming for non-blank terms.
- Data-service tests run under the `test` profile against an in-memory database. No new infrastructure is needed.
- Out of scope: every other service (including the API gateway and the GenAI service), the web UI, and any change to the matching rules for non-blank terms (for example, contains-search).
