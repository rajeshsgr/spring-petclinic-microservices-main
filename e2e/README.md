# PetClinic UI tests (Playwright)

These tests drive the real web UI in a browser. They run **after a merge**, against the deployed
`develop` stack, because the UI only exists once the services are running. Loom (or Jenkins) runs them
and attaches the result and the screenshots to the Jira story.

## Rules for writing a test (the coding agent follows these)

- One file per feature in `tests/`, named after the feature, for example `owner-search-empty-message.spec.ts`.
- Test only what a user can see and do, taken from the story's acceptance criteria.
- Locators: `getByRole`, `getByLabel`, `getByText`. Form fields have visible labels ("Last name", "City"). Never CSS chains, never `waitForTimeout`.
- Start with `await page.goto("/<route>")`, for example `/owners` or `/vets`. `baseURL` comes from the `BASE_URL` environment variable.
- Each test must leave the data as it found it, or create its own data with a unique name
  (for example `Rex-${Date.now()}`), because the stack is shared and tests run in order.
- Keep each test small: one behaviour, a few assertions.

Example:

```ts
import { test, expect } from "@playwright/test";

test("owners page can be searched by last name", async ({ page }) => {
  await page.goto("/owners");
  await page.getByLabel("Last name").fill("Franklin");
  await page.getByRole("button", { name: "Search" }).click();
  await expect(page.getByRole("link", { name: "George Franklin" })).toBeVisible();
});
```

## Running them yourself

```
cd e2e
npm install
npx playwright install chromium     # one time, downloads a browser
BASE_URL=http://localhost:8085 npx playwright test
npx playwright show-report
```

`npx playwright test --list` only checks that the files are valid. The factory runs that before a
story's code is approved, because it cannot run the tests without the deployed stack.
