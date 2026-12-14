# Feature Specification: Search owners by last name on the owners list

**Feature Branch**: `feature/US-10-search-owners-by-last-name-on-the-owners`

**Created**: 2026-12-14

**Status**: Draft

**Input**: User description: "US-10 Search owners by last name on the owners list — a clinic receptionist can type a last-name prefix into a search box on the owners list screen and press Search, so only matching owners are shown." (full intent: `specs/US-10/intent.md`)

**Affected modules**: `spring-petclinic-customers-service` (owners list endpoint and owner lookup), `spring-petclinic-api-gateway` (owners list screen in the hosted UI). No other module is changed.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Find owners by last-name prefix (Priority: P1)

A receptionist at the clinic front desk needs to pull up an owner quickly. On the owners list screen they type the start of the owner's last name (for example "dav") into a search box and press Search (button or Enter). The list then shows only owners whose last name starts with that text, regardless of upper/lower case, with the same columns as today (first name, last name, city, telephone).

**Why this priority**: This is the whole value of the feature — removing the need to scroll through every owner.

**Independent Test**: With the standard sample owners loaded, enter "dav" and press Search; only owners whose last name begins with "Dav" (e.g. Davis) are shown.

**Acceptance Scenarios**:

1. **Given** owners exist including one with last name "Davis", **When** the receptionist types "Davis" and presses Search, **Then** only owners whose last name starts with "Davis" are listed.
2. **Given** owners "Davis", "Davidson" and "McDavid" exist, **When** the receptionist types "dav" and presses Search, **Then** "Davis" and "Davidson" are listed and "McDavid" is not.
3. **Given** owners exist, **When** the receptionist types "DAVIS" or "davis", **Then** the same results are shown as for "Davis".
4. **Given** a search returns results, **When** the list is displayed, **Then** each row shows first name, last name, city and telephone exactly as on the unfiltered list.
5. **Given** the search box contains text, **When** the receptionist presses Enter in the box, **Then** the search runs as if Search had been clicked.

---

### User Story 2 - Clear feedback when nothing matches (Priority: P2)

When the receptionist searches for a last name that no owner has, the screen tells them so instead of showing an empty table.

**Why this priority**: Without it, an empty result is indistinguishable from a broken screen, but the feature is still usable without it.

**Independent Test**: Search for "Zzzz"; the message "No owners found" is shown and no owner rows are shown.

**Acceptance Scenarios**:

1. **Given** no owner's last name starts with "Zzzz", **When** the receptionist searches for "Zzzz", **Then** the list shows the message "No owners found".
2. **Given** a "No owners found" result is shown, **When** the receptionist searches again with a matching term, **Then** the message disappears and the matching owners are listed.

---

### User Story 3 - Return to the full list (Priority: P3)

After searching, the receptionist clears the search box and presses Search to see every owner again, exactly as the screen looks today.

**Why this priority**: Recovery path; also guarantees that the existing behaviour of the screen and of the owners list is preserved.

**Independent Test**: Clear the box (or enter only spaces) and press Search; the full owners list is shown, identical to the list shown on first opening the screen.

**Acceptance Scenarios**:

1. **Given** the owners list screen is opened, **When** no search has been made, **Then** the full owners list is shown exactly as today.
2. **Given** a filtered list is shown, **When** the receptionist empties the box (or leaves only whitespace) and presses Search, **Then** the full owners list is shown.
3. **Given** another system or screen requests the owners list without a search term, **When** the request is made, **Then** the response is identical in content and shape to today's.

---

### Edge Cases

- Search term with leading/trailing spaces (e.g. "  dav "): spaces are trimmed before matching, so it behaves like "dav".
- Search term containing `%` or `_`: these characters are matched literally, not as wildcards; e.g. "%" matches only last names that start with "%", which normally means no results and "No owners found".
- Search term that only matches part-way through a name (e.g. "vis" vs "Davis"): no match — matching is anchored to the start of the last name.
- Search term longer than the maximum stored last-name length (30 characters): rejected as invalid input by the owners service; the screen shows a short error message and keeps the previous list state. The search box itself limits input to 30 characters, so this only occurs for direct requests.
- Search term containing non-ASCII letters (e.g. "Ö"): matched case-insensitively as far as the stored data allows; no special accent folding.
- Owners service unavailable during a search: the screen shows the same error handling it uses today when the owners list cannot be loaded.
- The search term is not kept when the receptionist navigates away and comes back; the screen opens with an empty box and the full list.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The owners list screen MUST provide a search box for a last-name prefix and a Search button.
- **FR-002**: The search MUST run only when the receptionist presses the Search button or presses Enter in the search box; it MUST NOT run on each keystroke.
- **FR-003**: The owners list capability MUST accept an optional last-name search term. When the term is absent, empty, or whitespace-only, it MUST return all owners, identical in content and shape to the current behaviour.
- **FR-004**: When a non-blank term is given, the system MUST return only owners whose last name starts with the term (after trimming leading/trailing whitespace), compared case-insensitively.
- **FR-005**: Owners whose last name contains the term anywhere other than at the start MUST NOT be returned.
- **FR-006**: The characters `%` and `_` in the search term MUST be treated as literal characters, not as wildcards.
- **FR-007**: The response for a filtered search MUST have exactly the same shape and fields per owner as the unfiltered owners list.
- **FR-008**: The filtered list MUST show first name, last name, city and telephone per owner, unchanged from today.
- **FR-009**: When a search returns no owners, the screen MUST show the message "No owners found" in place of the owner rows.
- **FR-010**: A search term longer than 30 characters (after trimming) MUST be rejected as invalid input with a client-error response; the search box MUST limit input to 30 characters.
- **FR-011**: The search term MUST NOT be stored in the page address or persisted across navigation.
- **FR-012**: Automated tests MUST cover: prefix match, case-insensitivity, non-start ("contains") term not matching, literal `%`/`_`, no match, and empty/blank/absent term returning all owners, plus over-long term rejection — running against the in-memory test database, with no external services.
- **FR-013**: The request path from the screen to the owners service MUST use the existing gateway routing; no gateway routing or external configuration change is made.

### Key Entities

- **Owner**: A pet owner registered at the clinic. Relevant attributes: first name, last name (up to 30 characters, the search target), address, city, telephone. No attributes are added or changed.
- **Search term**: Transient text typed by the receptionist; trimmed; up to 30 characters; never stored.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: With up to 1,000 owners stored, a last-name search returns its results to the screen within 1 second.
- **SC-002**: For any search term, 100% of returned owners have a last name starting with the term (case-insensitive), and 100% of owners whose last name starts with the term are returned.
- **SC-003**: A receptionist can locate a known owner from the owners list in a single search action (type + Search), without scrolling, whenever the results fit on one screen.
- **SC-004**: Requests for the owners list without a search term return exactly the same results as before the change (verified by existing and new automated tests passing).
- **SC-005**: An empty result always shows "No owners found" — never a blank table.

## Assumptions

- Users are clinic staff (receptionists) using the existing owners list screen; no new roles or permissions are introduced.
- The search capability is an optional last-name parameter on the existing owners list request (`GET /owners?lastName=...`, reached from the UI via `/api/customer/owners?lastName=...`); the existing gateway route already forwards it, so no route change is needed.
- Only last-name prefix search is in scope. Searching by first name, pet name or city, changes to owner details/edit screens, and pagination are out of scope.
- Results are returned in the same order as the existing owners list; no new sort order is introduced.
- No schema change is needed: both the in-memory and MySQL schema scripts already index `owners.last_name`, which is sufficient for the 1-second target at 1,000 owners.
- 30 characters is used as the maximum term length because it is the maximum stored last-name length; longer terms can never match.
- Existing package layout is followed (controllers in `web/`, repositories alongside entities in `model/`), with no new service layer; external service configuration is not modified.
- Each changed module is built and tested with `./mvnw -B verify -pl <module> -am`.
