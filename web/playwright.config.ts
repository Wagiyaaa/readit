import { defineConfig, devices } from "@playwright/test";

const address = `http://127.0.0.1:${process.env.E2E_PORT ?? 8090}`;

export default defineConfig({
  testDir: "tests",
  forbidOnly: !!process.env.CI,
  fullyParallel: true,
  workers: 4,
  use: { baseURL: address, trace: "retain-on-failure" },
  projects: [
    { name: "desktop", use: devices["Desktop Chrome"] },
    { name: "phone", use: devices["Pixel 7"], grep: /@phone/ },
  ],
  webServer: {
    command: "clojure -X:e2e-server",
    cwd: "..",
    url: `${address}/api/feed`,
    timeout: 90_000,
  },
});
