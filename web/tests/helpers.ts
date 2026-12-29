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
  await expect(page.getByRole("button", { name: "Log out" })).toBeVisible();
  return username;
}

/** Waits for the answer, because opening another page first would cancel it. */
export async function logOut(page: Page) {
  await page.getByRole("button", { name: "Log out" }).click();
  await expect(page.getByRole("link", { name: "Log in" })).toBeVisible();
}

export async function createPostThroughApi(request: APIRequestContext, title: string) {
  const answer = await request.post("/api/posts", {
    data: { community: "clojure", title },
  });
  expect(answer.status()).toBe(201);
  return (await answer.json()).id as number;
}

export async function scrollToEnd(page: Page) {
  await expect(async () => {
    await page.keyboard.press("End");
    await expect(page.getByText("You've reached the end.")).toBeVisible({ timeout: 200 });
  }).toPass();
}

export const titles = (page: Page) => page.getByRole("article").getByRole("heading");

export { expect };
