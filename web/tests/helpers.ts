import {
  type APIRequestContext,
  test as base,
  expect,
  type Locator,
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

export async function box(part: Locator) {
  const found = await part.boundingBox();
  if (!found) throw new Error("It isn't on the page");
  return found;
}

/** Up to 2 px away from what we want counts as the same. */
export async function expectBox(
  part: Locator,
  wanted: { x?: number; y?: number; width?: number; height?: number },
) {
  const found = await box(part);
  for (const [name, size] of Object.entries(wanted)) {
    const difference = Math.abs(found[name as keyof typeof found] - size);
    expect(difference, `${name} of ${part}`).toBeLessThanOrEqual(2);
  }
}

export const expectBackground = (part: Locator, color: string) =>
  expect(part).toHaveCSS("background-color", color);

/** Presses Tab until `last` has focus, and lists what had it before. */
export async function tabUntil(page: Page, last: Locator) {
  const names: string[] = [];
  await expect(last).toBeVisible();
  for (let n = 0; n < 30; n++) {
    await page.keyboard.press("Tab");
    const focused = page.locator(":focus");
    await expect(focused).toHaveAccessibleName(/\w/);
    expect(
      await focused.evaluate((element) => {
        // The box around a comment shows the focus for the text in it
        const box = element.matches("textarea") && element.closest(".comment-box");
        const style = getComputedStyle(box || element);
        return `${style.outlineStyle} ${style.outlineWidth}`;
      }),
    ).toBe("solid 2px");
    names.push(
      await focused.evaluate(
        (element) => element.getAttribute("aria-label") ?? element.textContent ?? "",
      ),
    );
    if (await last.evaluate((element) => element === document.activeElement))
      return names;
  }
  throw new Error(`Tab didn't get there. It went to: ${names}`);
}

/** Texts with a contrast below 4.5 to 1. Works for plain backgrounds, as ours are. */
export const faintTexts = (page: Page) =>
  page.evaluate(() => {
    const canvas = document.createElement("canvas").getContext("2d");
    if (!canvas) throw new Error("No canvas");
    const parse = (color: string) => {
      canvas.clearRect(0, 0, 1, 1);
      canvas.fillStyle = color;
      canvas.fillRect(0, 0, 1, 1);
      return [...canvas.getImageData(0, 0, 1, 1).data] as [
        number,
        number,
        number,
        number,
      ];
    };
    const light = (color: number[]) =>
      color
        .slice(0, 3)
        .map((part) => part / 255)
        .map((part) => (part <= 0.04045 ? part / 12.92 : ((part + 0.055) / 1.055) ** 2.4))
        .reduce((sum, part, n) => sum + part * ([0.2126, 0.7152, 0.0722][n] ?? 0), 0);
    const backgroundOf = (element: Element | null): number[] => {
      if (!element) return parse("white");
      const color = parse(getComputedStyle(element).backgroundColor);
      return color[3] === 255 ? color : backgroundOf(element.parentElement);
    };
    const contrast = (one: number, other: number) =>
      (Math.max(one, other) + 0.05) / (Math.min(one, other) + 0.05);

    return [...document.querySelectorAll<HTMLElement>("body *")]
      .filter((element) => element.checkVisibility({ visibilityProperty: true }))
      .filter((element) =>
        [...element.childNodes].some(
          (node) => node.nodeType === Node.TEXT_NODE && node.textContent?.trim(),
        ),
      )
      .map((element) => {
        const text = light(parse(getComputedStyle(element).color));
        return {
          text: element.textContent?.slice(0, 30),
          contrast: contrast(text, light(backgroundOf(element))),
        };
      })
      .filter(({ contrast }) => contrast < 4.5);
  });

export { expect };

/** Writes a comment without the page, and returns its id. */
export async function writeThroughApi(
  request: APIRequestContext,
  postId: number,
  body: string,
  parentId?: number,
) {
  const answer = await request.post(`/api/posts/${postId}/comments`, {
    data: { body, "parent-id": parentId },
  });
  expect(answer.status()).toBe(201);
  return (await answer.json()).id as number;
}

/** The form around a text box, because a page can have more than one open. */
export const formWith = (page: Page, label: string) =>
  page.locator("form").filter({ has: page.getByLabel(label) });

/** The buttons for comments that are still at the server. */
export const moreReplies = (page: Page) =>
  page.getByRole("button", { name: /^\d+ more (comment|repl)/ });
