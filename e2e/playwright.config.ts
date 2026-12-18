import { defineConfig, devices } from "@playwright/test";

// The tests run against a deployed stack. BASE_URL is the address of the api-gateway,
// for example http://localhost:8085. Loom and Jenkins both set it.
const baseURL = process.env.BASE_URL || "http://localhost:8080";

export default defineConfig({
  testDir: "./tests",
  timeout: 30_000,
  expect: { timeout: 7_000 },
  retries: process.env.CI ? 1 : 0,
  workers: 1, // one shared stack and one shared database: keep the tests in order
  reporter: "list", // Loom and Jenkins pass --reporter=json on the command line
  use: {
    baseURL,
    // A screenshot after every test, passed or failed. It is the evidence attached to the Jira story.
    screenshot: "on",
    trace: "retain-on-failure",
    viewport: { width: 1280, height: 800 },
  },
  projects: [{ name: "chromium", use: { ...devices["Desktop Chrome"] } }],
});
