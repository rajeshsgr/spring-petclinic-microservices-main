// Sends the Playwright result and screenshots to Loom as evidence.
// Run after `playwright test` (even when it failed). Needs Node 18+ and the `tar` command.
//
// Environment:
//   LOOM_URL          e.g. http://host.docker.internal:8000
//   FACTORY_API_TOKEN the same value as in Loom's backend/.env
//   BASE_URL          the stack that was tested
//   STORIES           optional, comma separated story keys this run is evidence for (US-14,US-15)
//   BUILD_URL, GIT_COMMIT   optional, from Jenkins
import { execFileSync } from "node:child_process";
import { existsSync, readFileSync, writeFileSync } from "node:fs";

const loom = (process.env.LOOM_URL || "").replace(/\/$/, "");
if (!loom) {
  console.log("LOOM_URL is not set, skipping the upload");
  process.exit(0);
}
if (!existsSync("results.json")) {
  console.error("results.json not found: run playwright with the json reporter first");
  process.exit(1);
}
const stories = (process.env.STORIES || "").split(",").map((s) => s.trim()).filter(Boolean);
writeFileSync("meta.json", JSON.stringify({
  stories,
  build_url: process.env.BUILD_URL || "",
  commit: process.env.GIT_COMMIT || "",
  base_url: process.env.BASE_URL || "",
}));
const files = ["results.json", "meta.json", ...(existsSync("test-results") ? ["test-results"] : [])];
execFileSync("tar", ["czf", "ui-results.tgz", ...files]);

const res = await fetch(`${loom}/api/ui-tests/results`, {
  method: "POST",
  headers: { "X-Factory-Token": process.env.FACTORY_API_TOKEN || "", "Content-Type": "application/gzip" },
  body: readFileSync("ui-results.tgz"),
});
const text = await res.text();
console.log(`Loom answered ${res.status}: ${text}`);
if (!res.ok) process.exit(1);
