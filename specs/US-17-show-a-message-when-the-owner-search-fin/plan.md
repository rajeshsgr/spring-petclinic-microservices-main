# Implementation Plan: Show a message when the owner search finds nobody

**Branch**: `feature/US-17-show-a-message-when-the-owner-search-fin` | **Date**: 2026-12-18 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/US-17-show-a-message-when-the-owner-search-fin/spec.md`

## Summary

Today the Owners page (`/owners`) shows a "No owners found" row whenever the owner list is
empty, whether or not anyone has searched. This change ties the row to a completed search. The
Vue `OwnersPage` component gets a UI-only flag, `searchPerformed`, which `search()` sets to true.
A computed `showNoOwnersMessage` is true only when a search has been submitted, the request has
finished without failing, the term was not rejected (`searchError` is empty), and the list is
empty. The table row's `v-if` uses that computed value. Nothing else changes: the server code,
routes, request URL and the rest of the list rendering stay as they are. A Playwright spec
`e2e/tests/owner-search-empty-message.spec.ts` covers the four acceptance criteria. No
dependencies are added.

## Technical Context

**Language/Version**: JavaScript (ES modules, run in the browser with no build step) on Vue 3 (Composition API, loaded through the existing import map in `index.html`). The host module is Java 17 / Spring Boot (unchanged).

**Primary Dependencies**: Vue 3 and Vue Router (already vendored or loaded by the gateway front end). E2E uses the existing `@playwright/test` in `e2e/package.json`. **No new dependencies.**

**Storage**: N/A. The flag lives only in component state.

**Testing**: The `./mvnw -B verify -pl spring-petclinic-api-gateway -am` gate is unchanged, and the existing JUnit tests must keep passing. The new behaviour gets a browser test in `e2e/tests/owner-search-empty-message.spec.ts`. Locally that is checked with `npx playwright test --list`, and it runs against the deployed stack after merge (see `e2e/README.md`). The repo has no JS unit-test harness, and adding one would break the "no new dependencies" rule.

**Target Platform**: Modern browsers. The front end is served as static resources by `spring-petclinic-api-gateway`.

**Project Type**: Web application. This is a static SPA inside the gateway module.

**Performance Goals**: N/A. There is no extra request or work beyond one computed boolean.

**Constraints**: Front end only (FR-008). Use the exact text "No owners found" (FR-001). Search behaviour stays the same (FR-007).

**Scale/Scope**: One component, `scripts/pages/OwnersPage.js`, plus one new e2e spec file.

No NEEDS CLARIFICATION items remain. See [research.md](./research.md).

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Assessment | Status |
|-----------|-----------|--------|
| I. Java 17 / Spring Boot / Maven stack | No new language, framework or build tool. The existing Vue front end and existing Playwright suite are used. The module is verified with `./mvnw -B verify -pl spring-petclinic-api-gateway -am`. | PASS |
| II. Existing service layout | The change stays in the existing `static/scripts/pages/OwnersPage.js`. No new packages, layers or Java code. | PASS |
| III. Module isolation & REST-only | Only `spring-petclinic-api-gateway` (its static front end) changes. The new e2e spec lives in the repo-level `e2e/` folder. That folder is not a Maven module or service: it is the repo's designated UI test suite, and `e2e/README.md` asks for one spec per feature. No service, route or contract changes. | PASS (see note) |
| IV. Tested and verified | No new public Java methods or REST endpoints, so no new JUnit test is required. Existing tests must still pass under `verify`. The UI behaviour is covered by the Playwright spec. No tests are skipped. | PASS |
| V. Protected files & config | No `Jenkinsfile`, `.github/`, `docker-compose.yml`, root `pom.xml` or `docs/architecture.md` edits. No config changes. | PASS |
| VI. Input validation & secrets | No new input reaches the server. The existing 30-character limit (`maxlength` plus the server 400) is unchanged. No secrets. | PASS |
| VII. Branch/commit/PR conventions | The branch already matches `feature/US-17-…`. Commits and the PR must start with `US-17`. This run makes no commits. | PASS |

**Note on III**: The spec names only `spring-petclinic-api-gateway`. The e2e spec file is test-only and does not change any module's behaviour. The project convention in `e2e/README.md` asks for it. If reviewers see it as outside scope, it can be dropped and the change is still complete for FR-001–FR-009.

**Post-design re-check**: The Phase 1 design (data model, UI contract, quickstart) adds no violations. All gates PASS.

## Project Structure

### Documentation (this feature)

```text
specs/US-17-show-a-message-when-the-owner-search-fin/
├── intent.md
├── spec.md
├── plan.md              # This file
├── research.md          # Phase 0
├── data-model.md        # Phase 1
├── quickstart.md        # Phase 1
├── contracts/
│   └── owners-page-ui.md  # Phase 1: UI behaviour contract
├── checklists/
└── tasks.md             # Phase 2 (/speckit-tasks, not created here)
```

### Source Code (repository root)

```text
spring-petclinic-api-gateway/
└── src/main/resources/static/scripts/
    ├── pages/OwnersPage.js        # MODIFY: add searchPerformed flag + showNoOwnersMessage computed; change row v-if
    ├── utils/useRequest.js        # unchanged (provides loading / failed)
    └── api/client.js              # unchanged

e2e/
└── tests/owner-search-empty-message.spec.ts   # NEW: Playwright acceptance tests
```

**Structure Decision**: Keep the existing gateway static front-end layout. All logic stays in
`OwnersPage.js`'s `setup()`, following the component's current pattern of local `ref` state.
`useRequest.js` is not changed, so other pages are unaffected.

## Complexity Tracking

No constitution violations. Nothing to justify.
