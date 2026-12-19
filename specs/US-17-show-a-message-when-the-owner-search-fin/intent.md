# Intent: US-17 Show a message when the owner search finds nobody

## Goal
On the Find owners page (`/owners`), show the text "No owners found" when a search returns no owners. This tells the receptionist the search worked and found nobody, so the page does not look broken. This is a front-end change only.

## Acceptance criteria
- Searching for a last name that no owner has (e.g. "Zzzzzz") shows the text "No owners found".
- Searching for "Franklin" lists George Franklin and does not show "No owners found".
- Clearing the search lists all owners again and does not show "No owners found".
- "No owners found" is not shown when the page first loads, only after a search has been run.

## Affected services
- `spring-petclinic-api-gateway`: only the Vue.js frontend under `src/main/resources/static`, specifically the owners list/search page.
- No other service changes. customers-service already serves the owner data (`/owners`) through the gateway route `/api/customer/**`.

## Constraints
- Front end only. Do not change gateway Java code, routes, or any backend service or API contract.
- Keep the existing search behaviour and the existing owner list rendering. Only add the empty-result message.
- Use the exact text "No owners found".
- Follow the existing code style and structure of the frontend.
- Verify the module still builds: `./mvnw -B verify -pl spring-petclinic-api-gateway -am`.

## Out of scope
- Registering owners.
- Other pages.
- Backend changes.
- Changes to how the search works, such as matching rules or pagination.

## Assumptions
- The frontend can tell that a search was run (the user submitted the search, including an empty search that clears the filter). It tracks this with a UI state flag, such as "search performed".
- The message appears when a search has been run and the result list is empty. It is hidden otherwise, including while results are loading.
- If the owners endpoint returns an error, that is not the same as "no owners". The message is not shown, and existing error handling stays as it is.
- The message is plain text in the results area. No specific styling is required.
