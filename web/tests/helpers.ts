import {
  type APIRequestContext,
  test as base,
  expect,
  type Page,
} from "@playwright/test";

export const password = "correct horse battery";
export const uniqueName = () => `user_${Math.random().toString(36).slice(2, 10)}`;

// Every test also fails if the page breaks its own security policy or crashes
export const test = base.extend<{ watchForProblems: undefined }>({
  watchForProblems: [
    async ({ page }, use) => {
      const problems: string[] = [];
      page.on("pageerror", (error) => problems.push(error.message));
      page.on("console", (message) => {
        if (message.text().includes("Content Security Policy"))
          problems.push(message.text());
      });
      await use(undefined);
      expect(problems).toEqual([]);
    },
    { auto: true },
  ],
});

export async function fillAccountForm(page: Page, username: string, secret = password) {
  await page.getByLabel("Username").fill(username);
  await page.getByLabel("Password").fill(secret);
}

export async function signUp(page: Page) {
  const username = uniqueName();
  await page.goto("/signup");
  await fillAccountForm(page, username);
  await page.getByRole("button", { name: "Sign up" }).click();
  await expect(accountMenu(page)).toBeVisible();
  return username;
}

export const header = (page: Page) => page.getByRole("banner");

export const accountMenu = (page: Page) =>
  page.getByRole("button", { name: "Account menu" });

/** Waits for the answer, because opening another page first would cancel it. */
export async function logOut(page: Page) {
  await accountMenu(page).click();
  await page.getByRole("button", { name: "Log out" }).click();
  await expect(header(page).getByRole("link", { name: "Log In" })).toBeVisible();
}

export async function createPostThroughApi(
  request: APIRequestContext,
  title: string,
  body = "",
) {
  const answer = await request.post("/api/posts", {
    data: { community: "clojure", title, body },
  });
  expect(answer.status()).toBe(201);
  return (await answer.json()).id as number;
}

export async function scrollToEnd(page: Page) {
  await expect(async () => {
    await page.keyboard.press("End");
    await expect(page.getByText("You've reached the end.")).toBeVisible({ timeout: 200 });
  }).toPass({ intervals: [100] });
}

/**
 * Logging out opens the hot feed. This keeps the post out of it, because loading
 * the post again would correct an old vote by accident.
 */
export async function emptyHotFeed(page: Page) {
  await page.route("**/api/feed?sort=hot", (route) =>
    route.fulfill({ json: { posts: [], "next-cursor": null } }),
  );
}

/** Holds the first answer from `url` until you call `release`. */
export async function holdFirstAnswer(page: Page, url: string | RegExp) {
  let release = () => {};
  const released = new Promise<void>((resolve) => {
    release = resolve;
  });
  const held = { count: 0 };
  await page.route(url, async (route) => {
    const response = await route.fetch();
    if (held.count++ === 0) await released;
    await route.fulfill({ response });
  });
  return {
    arrived: () => expect.poll(() => held.count).toBeGreaterThan(0),
    /** Also gives the page time to use the answer, right or wrong. */
    async release() {
      const answer = page.waitForResponse(url);
      release();
      await (await answer).finished();
      await page.waitForTimeout(300);
    },
  };
}

export async function expectNoSidewaysScroll(page: Page) {
  const overflow = await page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );
  expect(overflow).toBe(0);
}

export const titles = (page: Page) => page.getByRole("article").getByRole("heading");

export { expect };
