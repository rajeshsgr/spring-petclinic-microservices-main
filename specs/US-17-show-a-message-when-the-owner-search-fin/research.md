# Research: US-17 Show a message when the owner search finds nobody

There were no NEEDS CLARIFICATION items in the Technical Context. The decisions below record how
the spec's behaviour maps onto the existing code
(`spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js`,
`scripts/utils/useRequest.js`).

## R1. Where the "search performed" state lives

- **Decision**: Add a local `ref(false)` named `searchPerformed` in `OwnersPage.setup()`. `search()`
  sets it to `true` before calling `state.reload()`.
- **Rationale**: The component already keeps all search state (`query`, `submittedTerm`,
  `searchError`) as local refs. Component state resets when the route is left and entered again,
  which meets the "leaving and returning" edge case without any extra code. The initial load runs
  through `onMounted` and never calls `search()`, so the flag stays false on first load (FR-003).
- **Alternatives considered**: (a) Treat a non-empty `submittedTerm` as "searched". Rejected
  because an empty or cleared search must also count (FR-004). (b) Put the state in the URL query
  or a global store. Rejected as unneeded scope, and it would change how navigation behaves.
  (c) Change `useRequest` to count runs. Rejected because that shared utility is used by other
  pages.

## R2. Condition for showing the message

- **Decision**: Add
  `showNoOwnersMessage = computed(() => searchPerformed.value && !state.loading.value && !state.failed.value && !searchError.value && owners.value.length === 0)`,
  and use it as the `v-if` of the existing `<tr><td colspan="5">No owners found</td></tr>` row.
- **Rationale**: Each part maps to a requirement. `searchPerformed` covers FR-003. `!loading`
  covers FR-005. `!failed` and `!searchError` cover FR-006. `length === 0` covers FR-001 and
  FR-002. The template already hides the whole results block while `loading` or `failed`, so those
  two checks repeat it. Keeping them makes the computed correct by itself and safe if the template
  layout changes later.
- **Alternatives considered**: Put the logic inline in the template. Rejected because a named
  computed is easier to read and to review against the spec.

## R3. Rejected (400) search term

- **Decision**: Rely on `searchError` being non-empty to hide the message. Do not touch `owners`
  on a 400.
- **Rationale**: On a 400 the loader sets `searchError` and returns without updating `owners`, so
  the previous list stays. With `!searchError` in the condition, the rejected attempt never
  triggers the message (spec edge case), and existing behaviour is kept (FR-007). In practice the
  input's `maxlength="30"` stops most such terms anyway.
- **Alternatives considered**: Clear `owners` on 400. Rejected because it changes existing list
  behaviour.

## R4. Message text and placement

- **Decision**: Keep the existing row, its exact text "No owners found", and its position in the
  table body. Only its `v-if` changes.
- **Rationale**: The spec's Assumptions accept the current position. Keeping it means no styling
  or layout change and the smallest possible diff.

## R5. Testing approach without new dependencies

- **Decision**: Add `e2e/tests/owner-search-empty-message.spec.ts` with Playwright (already in
  `e2e/package.json`). It follows the `e2e/README.md` rules: `getByLabel` / `getByRole` /
  `getByText` locators, no `waitForTimeout`, and read-only against the sample data. Locally, check
  it with `npx playwright test --list`. Prove the gateway module with
  `./mvnw -B verify -pl spring-petclinic-api-gateway -am`.
- **Rationale**: The repo has no JS unit-test runner, and adding Jest or Vitest would break
  "add no new dependencies". No Java code changes, so Principle IV needs no new JUnit test.
- **Alternatives considered**: (a) Add a JS unit-test framework. Rejected (new dependency).
  (b) Test with HtmlUnit or Selenium in Java. Rejected (new dependency).

## R6. Waiting for the search to finish in tests

- **Decision**: In e2e tests, after clicking **Search**, wait for a positive outcome before
  asserting that something is absent. For example, wait for the "George Franklin" link before
  asserting that "No owners found" has count 0. For the empty case, assert that "No owners found"
  is visible (Playwright retries until it appears).
- **Rationale**: While a search loads, the page shows a spinner instead of the table. An
  absence check made too early could pass for the wrong reason. Anchoring on a visible element
  avoids `waitForTimeout`, as the README requires.
