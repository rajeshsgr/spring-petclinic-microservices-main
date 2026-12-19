# Feature Specification: Show a message when the owner search finds nobody

**Feature Branch**: `feature/US-17-show-a-message-when-the-owner-search-fin`

**Created**: 2026-12-18

**Status**: Draft

**Input**: User description: "US-17 Show a message when the owner search finds nobody — On the Find owners page (`/owners`), show the text "No owners found" when a search returns no owners, so the receptionist knows the search worked and found nobody. Front-end change only." (full intent in `intent.md` in this directory)

**Affected module**: `spring-petclinic-api-gateway` — only the browser front end it serves (the Owners list/search page). No other module, gateway route, back-end service or API contract changes.

## Current Behaviour (context)

The Owners page shows the line "No owners found" in the results table whenever the owner list is
empty, whether or not the user has searched. The message therefore depends only on the list being
empty, not on a search having been run. This feature ties the message to a completed search, as
described below.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - See that a search found nobody (Priority: P1)

A receptionist types a last name on the Owners page and submits the search. No owner has that last
name. The page shows "No owners found" in the results area, so the receptionist knows the search ran
and there were simply no matches, and does not think the page is broken.

**Why this priority**: This is the whole point of the story. Without it an empty result looks like a
fault.

**Independent Test**: Open the Owners page, search for "Zzzzzz" and check that "No owners found" is
shown and no owner rows are listed.

**Acceptance Scenarios**:

1. **Given** the Owners page is open, **When** the receptionist searches for "Zzzzzz" (a last name no owner has), **Then** the text "No owners found" is shown in the results area and no owner rows are listed.
2. **Given** a search for "Zzzzzz" has just shown "No owners found", **When** the receptionist searches for another last name that no owner has, **Then** "No owners found" is still shown once that search has finished.

---

### User Story 2 - Matching and cleared searches do not show the message (Priority: P1)

When a search does find owners, or when the receptionist clears the search to list everyone again,
the matching owners are listed as before and the empty-result message does not appear.

**Why this priority**: Showing the message next to real results, or after clearing the search, would
be confusing and would contradict the list itself. It has the same priority as Story 1 because both
are needed for the message to be trustworthy.

**Independent Test**: Search for "Franklin" and check that George Franklin is listed and "No owners
found" is not shown. Then clear the search box, submit, and check that all owners are listed and
"No owners found" is not shown.

**Acceptance Scenarios**:

1. **Given** the Owners page is open, **When** the receptionist searches for "Franklin", **Then** George Franklin is listed and "No owners found" is not shown.
2. **Given** a search for "Zzzzzz" is showing "No owners found", **When** the receptionist clears the search box and submits, **Then** all owners are listed again and "No owners found" is not shown.
3. **Given** a search for "Zzzzzz" is showing "No owners found", **When** the receptionist searches for "Franklin", **Then** George Franklin is listed and "No owners found" is no longer shown.

---

### User Story 3 - No message before any search (Priority: P2)

When the receptionist first opens the Owners page, before submitting any search, the empty-result
message is not shown, even if the initial owner list happens to be empty.

**Why this priority**: The message only means something as the answer to a search. Showing it on
first load would say a search found nothing when none was run.

**Independent Test**: Open (or reload) the Owners page without submitting a search and check that
"No owners found" is not shown.

**Acceptance Scenarios**:

1. **Given** the receptionist navigates to the Owners page, **When** the page has finished loading and no search has been submitted, **Then** "No owners found" is not shown.
2. **Given** there are no owners at all in the system, **When** the receptionist opens the Owners page without searching, **Then** "No owners found" is not shown; **and When** they then submit a search (including an empty one), **Then** "No owners found" is shown.

---

### Edge Cases

- **Search still loading**: While a submitted search is in progress, "No owners found" is not shown. It appears only after the search has finished and returned an empty list.
- **Owner data fails to load** (server or network error): this is not the same as "no owners". "No owners found" is not shown, and the existing failure display stays as it is.
- **Search term rejected as too long** (existing validation message "Search term must be 30 characters or fewer."): that existing validation message is shown as it is today. The search did not run successfully, so "No owners found" is not shown because of this attempt.
- **Whitespace-only search**: treated the same as a cleared (empty) search, as today. All owners are listed and the message is not shown unless the full list is empty.
- **Leaving and returning to the page**: when the receptionist goes to the Owners page again, it starts in the "no search yet" state, so the message is not shown until a new search is submitted.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The Owners page MUST show the exact text "No owners found" in the results area when a submitted search has finished successfully and returned no owners.
- **FR-002**: The Owners page MUST NOT show "No owners found" when a submitted search returns one or more owners.
- **FR-003**: The Owners page MUST NOT show "No owners found" before the receptionist has submitted a search since the page was opened.
- **FR-004**: Submitting an empty (cleared) search MUST count as a search. It lists all owners as today. "No owners found" is shown only if that full list is empty.
- **FR-005**: The Owners page MUST NOT show "No owners found" while a search is still loading.
- **FR-006**: The Owners page MUST NOT show "No owners found" when loading owner data fails or the search term is rejected. Existing error and validation messages MUST stay unchanged.
- **FR-007**: Existing search behaviour (matching rules, the request made, the 30-character limit and its message) and the existing owner list display (columns, links to owner details, pet names) MUST stay unchanged.
- **FR-008**: The change MUST be limited to the browser front end served by `spring-petclinic-api-gateway`. No gateway server code, routes, other services or API contracts may change.
- **FR-009**: The `spring-petclinic-api-gateway` module MUST still build and pass its checks with `./mvnw -B verify -pl spring-petclinic-api-gateway -am`.

### Key Entities

- **Owner search state (UI only)**: whether the receptionist has submitted a search since opening the page, together with the current result list. It is not stored on the server or kept after leaving the page.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In 100% of searches that match no owner (e.g. "Zzzzzz"), the receptionist sees "No owners found" as soon as the search finishes.
- **SC-002**: In 0% of cases is "No owners found" shown together with one or more listed owners, on first page load, while a search is loading, or when owner data could not be loaded.
- **SC-003**: All four acceptance criteria from the intent (Zzzzzz → message; Franklin → George Franklin, no message; cleared search → all owners, no message; first load → no message) pass when checked in a browser.
- **SC-004**: Existing owner search results are unchanged: the same search terms return the same owners as before the change.

## Assumptions

- "A search has been run" means the receptionist submitted the search form at least once since opening the page. A submitted empty search, which clears the filter, counts.
- The demo data contains George Franklin and no owner with the last name "Zzzzzz", so these work as test values.
- The message is plain text in the existing results area. No new styling, icon or layout is needed. Keeping the current position in the results table is acceptable.
- A failed search (server/network error or rejected term) is handled entirely by the existing error display. The empty-result message plays no part in it.
- The front end can show this state without any new back-end data, because an empty result list from a successful search is enough.
- Out of scope: registering owners, other pages, back-end changes, and changes to how searching works (matching rules, pagination).
