import { defineConfig, devices } from "@playwright/test";

export default defineConfig({
  testDir: "tests",
  forbidOnly: !!process.env.CI,
  fullyParallel: true,
  workers: 4,
  use: { baseURL: "http://127.0.0.1:8090", trace: "retain-on-failure" },
  projects: [
    { name: "desktop", use: devices["Desktop Chrome"] },
    { name: "phone", use: devices["Pixel 7"], grep: /@phone/ },
  ],
  webServer: {
    command: "clojure -X:e2e-server",
    cwd: "..",
    url: "http://127.0.0.1:8090/api/feed",
    timeout: 90_000,
  },
});
