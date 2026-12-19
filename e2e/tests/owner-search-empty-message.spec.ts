import { test, expect, type Page } from "@playwright/test";

// US-17: the Owners page shows "No owners found" only after a submitted search finishes with no
// owners. Uses the sample data loaded at start-up (George Franklin exists, nobody is called Zzzzzz or
// Qqqqqq). Read-only: no data is created or changed.

const NO_MATCH = "Zzzzzz";
const OTHER_NO_MATCH = "Qqqqqq";

async function searchFor(page: Page, lastName: string) {
  await page.getByLabel("Last name").fill(lastName);
  await page.getByRole("button", { name: "Search" }).click();
}

function noOwnersMessage(page: Page) {
  return page.getByText("No owners found", { exact: true });
}

function georgeFranklin(page: Page) {
  return page.getByRole("link", { name: "George Franklin" });
}

test.describe("US-17 owner search empty-result message", () => {
  test.beforeEach(async ({ page }) => {
    await page.goto("/owners");
    await expect(page.getByLabel("Last name")).toBeVisible();
  });

  test("search with no match shows No owners found", async ({ page }) => {
    await searchFor(page, NO_MATCH);
    await expect(noOwnersMessage(page)).toBeVisible();
    await expect(georgeFranklin(page)).toHaveCount(0);
  });

  test("a second no-match search still shows the message", async ({ page }) => {
    await searchFor(page, NO_MATCH);
    await expect(noOwnersMessage(page)).toBeVisible();

    await searchFor(page, OTHER_NO_MATCH);
    await expect(noOwnersMessage(page)).toBeVisible();
    await expect(georgeFranklin(page)).toHaveCount(0);
  });

  test("matching search lists owner without message", async ({ page }) => {
    await searchFor(page, "Franklin");
    await expect(georgeFranklin(page)).toBeVisible();
    await expect(noOwnersMessage(page)).toHaveCount(0);
  });

  test("clearing the search lists all owners without message", async ({ page }) => {
    await searchFor(page, NO_MATCH);
    await expect(noOwnersMessage(page)).toBeVisible();

    await searchFor(page, "");
    await expect(georgeFranklin(page)).toBeVisible();
    await expect(noOwnersMessage(page)).toHaveCount(0);
  });

  test("matching search after a no-match search hides the message", async ({ page }) => {
    await searchFor(page, NO_MATCH);
    await expect(noOwnersMessage(page)).toBeVisible();

    await searchFor(page, "Franklin");
    await expect(georgeFranklin(page)).toBeVisible();
    await expect(noOwnersMessage(page)).toHaveCount(0);
  });

  test("first load shows no message", async ({ page }) => {
    await expect(georgeFranklin(page)).toBeVisible();
    await expect(noOwnersMessage(page)).toHaveCount(0);
  });

  test("returning to the page resets the state", async ({ page }) => {
    await searchFor(page, NO_MATCH);
    await expect(noOwnersMessage(page)).toBeVisible();

    await page.goto("/");
    await page.goto("/owners");
    await expect(georgeFranklin(page)).toBeVisible();
    await expect(noOwnersMessage(page)).toHaveCount(0);
  });
});
