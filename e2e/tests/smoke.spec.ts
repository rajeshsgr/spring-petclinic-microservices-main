import { test, expect } from "@playwright/test";

// Smoke tests for the PetClinic web UI served by the api-gateway. They use the pages and sample data
// that PetClinic loads at start-up (owner George Franklin, vet Helen Leary). If a locator is wrong for
// your stack, fix it here once.

test.describe("smoke", () => {
  test("home page loads", async ({ page }) => {
    const res = await page.goto("/");
    expect(res?.status()).toBeLessThan(400);
    await expect(page.getByRole("heading", { name: "Welcome to Petclinic" })).toBeVisible();
  });

  test("owners page lists the sample owners", async ({ page }) => {
    await page.goto("/owners");
    await expect(page.getByRole("link", { name: "George Franklin" })).toBeVisible();
  });

  test("vets page lists the sample vets", async ({ page }) => {
    await page.goto("/vets");
    await expect(page.getByText("Helen Leary")).toBeVisible();
  });

  test("register owner form has its fields", async ({ page }) => {
    await page.goto("/");
    await page.getByRole("link", { name: /register owner/i }).click();
    for (const label of ["First name", "Last name", "Address", "City", "Telephone"]) {
      await expect(page.getByLabel(label)).toBeVisible();
    }
    await expect(page.getByRole("button", { name: "Submit" })).toBeVisible();
  });
});
