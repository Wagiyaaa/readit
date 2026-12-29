import { createHash, randomUUID } from "node:crypto";
import { resolve } from "node:path";
import { defineConfig, devices } from "@playwright/test";

const repo = resolve(import.meta.dirname, "..");

// Each copy of the repo gets its own port, worked out from its full path
const pathNumber = createHash("sha256").update(repo).digest().readUInt32BE();
const port = 20000 + (pathNumber % 10000);
const address = `http://127.0.0.1:${port}`;

// Two copies could still end up on one port, so tests/ourServer.ts checks this
process.env.E2E_RUN_ID ??= randomUUID();

export default defineConfig({
  testDir: "tests",
  globalSetup: "./tests/ourServer.ts",
  forbidOnly: true,
  fullyParallel: true,
  workers: 4,
  use: { baseURL: address, trace: "retain-on-failure" },
  projects: [
    { name: "desktop", use: devices["Desktop Chrome"] },
    { name: "phone", use: devices["Pixel 7"], grep: /@phone/ },
  ],
  webServer: {
    command: "clojure -X:e2e-server",
    cwd: repo,
    url: `${address}/health`,
    env: { E2E_PORT: String(port), E2E_RUN_ID: process.env.E2E_RUN_ID },
    timeout: 90_000,
  },
});
