import type { Locator, Page } from "@playwright/test";
import {
  createPostThroughApi,
  expect,
  expectNoSidewaysScroll,
  header,
  holdFirstAnswer,
  signUp,
  test,
  titles,
} from "./helpers";

// See docs/checklists/home-look.md for what these protect. The sizes and colours are
// the ones in DESIGN.md.

const wide = { width: 1876, height: 946 };
const posts = (page: Page) => page.getByRole("article");
const sideMenu = (page: Page) => page.locator(".side-menu");
const signUpPanel = (page: Page) => page.getByRole("region", { name: "Join Readit" });

/** Fills the feed with posts made for the test. */
async function showPosts(page: Page, changes: Record<string, unknown>[]) {
  const post = {
    community: "baking",
    author: "someone",
    title: "A title",
    body: "",
    score: 1,
    "my-vote": "none",
    "comment-count": 0,
    "created-at": new Date(Date.now() - 5 * 3600 * 1000).toISOString(),
  };
  await page.route("**/api/feed?*", (route) =>
    route.fulfill({
      json: {
        posts: changes.map((change, n) => ({ ...post, id: n + 1, ...change })),
        "next-cursor": null,
      },
    }),
  );
}

async function box(part: Locator) {
  const found = await part.boundingBox();
  if (!found) throw new Error("It isn't on the page");
  return found;
}

/** Up to 2 px away from what we want counts as the same. */
async function expectBox(
  part: Locator,
  wanted: { x?: number; y?: number; width?: number; height?: number },
) {
  const found = await box(part);
  for (const [name, size] of Object.entries(wanted)) {
    const difference = Math.abs(found[name as keyof typeof found] - size);
    expect(difference, `${name} of ${part}`).toBeLessThanOrEqual(2);
  }
}

const expectBackground = (part: Locator, color: string) =>
  expect(part).toHaveCSS("background-color", color);

test("the sizes and dark colours are Reddit's, logged in", async ({ page }) => {
  await page.setViewportSize(wide);
  await page.emulateMedia({ colorScheme: "dark" });
  await signUp(page);
  await showPosts(page, [{ body: "word ".repeat(400) }, {}]);
  await page.goto("/");
  await expect(posts(page)).toHaveCount(2);

  await expectBackground(page.locator("body"), "rgb(14, 17, 19)");
  await expectBox(header(page), { x: 0, y: 0, height: 56 });
  await expect(header(page)).toHaveCSS("border-bottom", "1px solid rgb(62, 65, 66)");
  await expectBox(page.locator(".logo span"), { x: 22 });
  const search = page.getByRole("searchbox");
  await expectBox(search, { x: (1876 - 560) / 2, width: 560, height: 42 });
  await expectBackground(search, "rgb(42, 50, 54)");

  await expectBox(sideMenu(page), { x: 0, width: 270 });
  await expect(sideMenu(page)).toHaveCSS("border-right", "1px solid rgb(62, 65, 66)");
  const home = sideMenu(page).getByRole("link", { name: "Home" });
  await expectBox(home, { x: 15, width: 231, height: 40 });
  await expectBackground(home, "rgb(42, 50, 54)");
  await expect(home).toHaveCSS("color", "rgb(219, 228, 233)");
  await expect(home).toHaveCSS("border-radius", "8px");
  const fold = sideMenu(page).getByRole("button", { name: "Menu" });
  await expectBox(fold, { x: 270 - 16, width: 32, height: 32 });
  await expect(sideMenu(page).getByText("Resources")).toHaveCSS(
    "color",
    "rgb(116, 135, 145)",
  );

  const main = await box(page.getByRole("main"));
  expect(Math.abs(main.width - 732)).toBeLessThanOrEqual(2);
  const about = page.getByRole("complementary");
  await expectBox(about, { x: main.x + 732 + 24, width: 316 });
  await expectBackground(about, "rgb(0, 0, 0)");

  const hot = page.getByRole("link", { name: "Hot" });
  await expectBox(hot, { x: main.x + 16 });
  await expect(hot).toHaveCSS("color", "rgb(238, 241, 243)");
  await expect(hot).toHaveCSS("border-bottom-width", "2px");
  await expect(page.getByRole("link", { name: "New" })).toHaveCSS(
    "color",
    "rgb(139, 162, 173)",
  );

  const post = posts(page).first();
  await expect(page.locator(".posts li").first()).toHaveCSS(
    "border-bottom",
    "1px solid rgb(38, 40, 42)",
  );
  const picture = post.locator(".picture");
  const text = post.locator(".post-body");
  await expectBox(picture, { x: main.x + 16, width: 24, height: 24 });
  await expectBox(titles(page).first(), { x: main.x + 16, height: 24 });
  await expect(titles(page).first()).toHaveCSS("font-size", "18px");
  await expect(titles(page).first()).toHaveCSS("font-weight", "600");
  await expect(titles(page).first()).toHaveCSS("color", "rgb(238, 241, 243)");
  await expectBox(text, { width: 700, height: 60 }); // three lines
  await expect(text).toHaveCSS("font-size", "14px");
  await expect(text).toHaveCSS("color", "rgb(183, 202, 212)");
  await expect(post.locator("time")).toHaveCSS("color", "rgb(139, 162, 173)");

  const votes = post.locator(".votes");
  const comments = post.getByRole("link", { name: "0 comments" });
  const share = post.getByRole("button", { name: "Share" });
  for (const pill of [votes, comments, share]) {
    await expectBox(pill, { height: 32 });
    await expectBackground(pill, "rgb(42, 50, 54)");
    await expect(pill).toHaveCSS("color", "rgb(238, 241, 243)");
    await expect(pill).toHaveCSS("border-radius", "999px");
  }
  await expect(share).toHaveCSS("font-size", "12px");
  const [first, second, third] = [
    await box(votes),
    await box(comments),
    await box(share),
  ];
  expect(second.x - first.x - first.width).toBeCloseTo(12, 0);
  expect(third.x - second.x - second.width).toBeCloseTo(12, 0);
});

test("logged out, the sign-up panel is on the left", async ({ page }) => {
  await page.setViewportSize(wide);
  await page.emulateMedia({ colorScheme: "dark" });
  await page.goto("/");
  await expectBox(signUpPanel(page), { x: 14, width: 283 });
  await expectBackground(signUpPanel(page), "rgb(0, 0, 0)");
  await expect(signUpPanel(page)).toHaveCSS("border-radius", "16px");
  await expect(sideMenu(page)).toHaveCount(0);
  await expectBackground(
    header(page).getByRole("link", { name: "Log In" }),
    "rgb(217, 57, 0)",
  );
  await expectBox(page.getByRole("main"), { width: 732 });

  await signUpPanel(page).getByRole("link", { name: "Log In" }).click();
  await expect(page.getByRole("heading", { name: "Log in" })).toBeVisible();
  await page.goBack();
  await signUpPanel(page).getByRole("link", { name: "Sign Up" }).click();
  await expect(page.getByRole("heading", { name: "Sign up" })).toBeVisible();
});

test("the menu works when the browser refuses to store anything", async ({ page }) => {
  await page.addInitScript(() => {
    Object.defineProperty(window, "localStorage", {
      get() {
        throw new Error("denied");
      },
    });
  });
  await page.setViewportSize(wide);
  await signUp(page);
  const fold = sideMenu(page).getByRole("button", { name: "Menu" });
  await expect(fold).toHaveAttribute("aria-expanded", "true");
  await fold.click();
  await expect(fold).toHaveAttribute("aria-expanded", "false");
});

test("the menu folds, and stays folded after a reload", async ({ page }) => {
  await signUp(page);
  const home = sideMenu(page).getByRole("link", { name: "Home" });
  const fold = sideMenu(page).getByRole("button", { name: "Menu" });
  await expect(home).toBeVisible();
  await expect(signUpPanel(page)).toHaveCount(0);
  await expect(fold).toHaveAttribute("aria-expanded", "true");
  await fold.click();
  await expect(home).toBeHidden();
  await page.reload();
  await expect(fold).toHaveAttribute("aria-expanded", "false");
  await expect(home).toBeHidden();
  await fold.click();
  await page.reload();
  await expect(home).toBeVisible();
});

test("your own vote shows in the colour and in the button", async ({ page }) => {
  await signUp(page);
  const title = `Colour me ${Math.random()}`;
  await createPostThroughApi(page.request, title);
  await page.goto("/?sort=new");
  const post = posts(page).filter({ hasText: title });
  const votes = post.locator(".votes");
  const up = post.getByRole("button", { name: "Upvote" });
  const down = post.getByRole("button", { name: "Downvote" });
  await up.click();
  await expectBackground(votes, "rgb(217, 57, 0)");
  await expect(votes).toHaveCSS("color", "rgb(255, 255, 255)");
  await expect(up).toHaveAttribute("aria-pressed", "true");
  await down.click();
  await expectBackground(votes, "rgb(106, 92, 255)");
  await expect(down).toHaveAttribute("aria-pressed", "true");
  await expect(up).toHaveAttribute("aria-pressed", "false");
});

test("Share copies the address of the post, and says so", async ({ page, context }) => {
  await context.grantPermissions(["clipboard-read", "clipboard-write"]);
  await page.goto("/");
  const post = posts(page).first();
  const link = await post.getByRole("heading").getByRole("link").getAttribute("href");
  await post.getByRole("button", { name: "Share" }).click();
  await expect(post.getByRole("status")).toHaveText("Link copied");
  const copied = await page.evaluate(() => navigator.clipboard.readText());
  expect(copied).toBe(new URL(link ?? "", page.url()).href);
  await expect(post.getByRole("status")).toBeHidden();
});

test("Share says when it couldn't copy", async ({ page }) => {
  await page.addInitScript(() => {
    navigator.clipboard.writeText = () => Promise.reject(new Error("Not allowed"));
  });
  await page.goto("/");
  const post = posts(page).first();
  await post.getByRole("button", { name: "Share" }).click();
  await expect(post.getByRole("status")).toHaveText("Couldn't copy the link");
});

test("titles, texts and numbers of any size fit", async ({ page }) => {
  const html = "<b>Bold</b> <script>alert(1)</script>";
  await showPosts(page, [
    { title: "A very long title ".repeat(17), body: "Long text. ".repeat(500) },
    { title: `Is ${"letsGoOn".repeat(30)} a word?`, body: "w".repeat(3000) },
    { title: "🥐🧑‍🍳 パンが焼けた", body: "🎉".repeat(300) },
    { title: html, body: html },
    { score: -57, "comment-count": 1 },
    { score: 1234, "comment-count": 15_321 },
    { score: -1999, "comment-count": 999 },
  ]);
  for (const width of [320, 1876]) {
    await page.setViewportSize({ width, height: 900 });
    await page.goto("/");
    await expect(titles(page)).toHaveCount(7);
    await expect(titles(page).nth(3)).toHaveText(html);
    for (const text of await page.locator(".post-body").all()) {
      expect((await box(text)).height).toBeLessThanOrEqual(61);
    }
    await expect(page.locator(".score")).toContainText([
      "1 point",
      "1 point",
      "1 point",
      "1 point",
      "-57 points",
      "1.2K points",
      "-2K points",
    ]);
    await expect(posts(page).nth(5)).toContainText("15.3K comments");
    await expectNoSidewaysScroll(page);
    // Nothing sticks out of its post, or is cut off where it can't be seen
    const sticksOut = await posts(page).evaluateAll(
      (all) => all.filter((post) => post.scrollWidth > post.clientWidth).length,
    );
    expect(sticksOut).toBe(0);
  }
});

test("the page stays still while posts load", async ({ page }) => {
  const feed = await holdFirstAnswer(page, "**/api/feed?*");
  await page.goto("/");
  await feed.arrived();
  const placeholder = page.locator(".post-placeholder").first();
  await expect(placeholder).toBeVisible();
  const before = await box(placeholder);
  const tabs = await box(page.getByLabel("Sort posts"));
  await feed.release();
  await expect(titles(page).first()).toBeVisible();
  const after = await box(page.locator(".posts > li").first());
  expect([after.x, after.y, after.width]).toEqual([before.x, before.y, before.width]);
  expect(await box(page.getByLabel("Sort posts"))).toEqual(tabs);
});

test("nothing moves into place when we learn who is reading", async ({ page }) => {
  await signUp(page);
  await page.setViewportSize(wide);
  const me = await holdFirstAnswer(page, "**/api/me");
  await page.goto("/");
  await me.arrived();
  await expect(page.getByRole("main")).toBeHidden();
  await expect(page.locator("article").first()).toBeAttached();
  await me.release();
  await expect(titles(page).first()).toBeVisible();
  await expect(sideMenu(page)).toBeVisible();
});

test("an empty feed says so", async ({ page }) => {
  await showPosts(page, []);
  await page.goto("/");
  await expect(page.getByText("No posts yet.")).toBeVisible();
  await expect(page.locator(".post-placeholder")).toHaveCount(0);
});

test("placeholders stand still for people who want less movement", async ({ page }) => {
  await page.route("**/api/feed?*", () => {}); // never answers
  const placeholder = page.locator(".post-placeholder").first();
  await page.goto("/");
  await expect(placeholder).toHaveCSS("animation-name", "breathe");
  await page.emulateMedia({ reducedMotion: "reduce" });
  await expect(placeholder).toHaveCSS("animation-name", "none");
});

/** Presses Tab until `last` has focus, and lists what had it before. */
async function tabUntil(page: Page, last: Locator) {
  const names: string[] = [];
  await expect(last).toBeVisible();
  for (let n = 0; n < 30; n++) {
    await page.keyboard.press("Tab");
    const focused = page.locator(":focus");
    await expect(focused).toHaveAccessibleName(/\w/);
    expect(
      await focused.evaluate((element) => {
        const style = getComputedStyle(element);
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

test("everything can be reached with the keyboard", async ({ page }) => {
  await signUp(page);
  await showPosts(page, [{}]);
  await page.goto("/");
  expect(
    await tabUntil(page, posts(page).getByRole("button", { name: "Share" })),
  ).toEqual([
    "Readit",
    "Search posts",
    "Search",
    "Create",
    "Account menu",
    "Menu",
    "Home",
    "Resources",
    "Source code",
    "Hot",
    "New",
    "A title",
    "Upvote",
    "Downvote",
    "0 comments",
    "Share",
  ]);

  await page.getByRole("button", { name: "Account menu" }).focus();
  await page.keyboard.press("Enter");
  await page.keyboard.press("Tab");
  await expect(page.getByRole("button", { name: "Log out" })).toBeFocused();
  await page.keyboard.press("Escape");
  await expect(page.getByRole("button", { name: "Account menu" })).toBeFocused();
});

/** Texts with a contrast below 4.5 to 1. Works for plain backgrounds, as ours are. */
const faintTexts = (page: Page) =>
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

for (const colorScheme of ["dark", "light"] as const) {
  test(`all text is easy to read in ${colorScheme} mode`, async ({ page }) => {
    await page.emulateMedia({ colorScheme });
    // Enough communities to see every colour a picture can have
    await showPosts(page, [
      { "my-vote": "up" },
      { "my-vote": "down", body: "Some text" },
      ...Array.from({ length: 26 }, (_, n) => ({
        community: String.fromCharCode(97 + n),
      })),
    ]);
    await page.goto("/");
    await expect(posts(page)).toHaveCount(28);
    expect(await faintTexts(page)).toEqual([]);
    await titles(page).nth(1).hover();
    expect(await faintTexts(page)).toEqual([]);

    await signUp(page);
    await page.getByRole("button", { name: "Account menu" }).click();
    expect(await faintTexts(page)).toEqual([]);

    await page.goto("/");
    await page.getByRole("searchbox").hover();
    // A placeholder isn't an element, so show its colours in one that is
    await page.getByRole("searchbox").evaluate((input) => {
      const text = document.createElement("p");
      text.textContent = "Search Readit";
      text.style.color = getComputedStyle(input, "::placeholder").color;
      text.style.background = getComputedStyle(input).backgroundColor;
      document.body.append(text);
    });
    expect(await faintTexts(page)).toEqual([]);
  });
}

test("nothing scrolls sideways at any width", async ({ page }) => {
  const expectItFits = async () => {
    for (const width of [320, 390, 575, 768, 959, 1024, 1200, 1440, 1876]) {
      await page.setViewportSize({ width, height: 800 });
      await expectNoSidewaysScroll(page);
      for (const part of await header(page).locator("a:visible, input").all()) {
        await expect(part).toBeInViewport({ ratio: 1 });
      }
    }
  };
  await page.goto("/");
  await expect(titles(page).first()).toBeVisible();
  await expectItFits();
  await signUp(page);
  await expect(titles(page).first()).toBeVisible();
  await expectItFits();
});

test("on a phone the menu opens from a button @phone", async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 800 });
  await page.goto("/?sort=new");
  const menu = page.locator("#popup-menu");
  const home = menu.getByRole("link", { name: "Home" });
  await expect(home).toBeHidden();
  const open = header(page).getByRole("button", { name: "Menu" });
  await open.click();
  await expect(menu.getByRole("link", { name: "Source code" })).toBeVisible();
  await expect(menu).toContainText("isn't affiliated with Reddit");
  await page.keyboard.press("Escape");
  await expect(home).toBeHidden();
  await open.click();
  await home.click();
  await expect(page).toHaveURL("/");
  await expect(home).toBeHidden();
  await expectNoSidewaysScroll(page);
});

test("every link and button in the page is one that works", async ({ page }) => {
  await showPosts(page, [{}]);
  const controls = () =>
    page
      .locator("a:visible, button:visible, summary:visible")
      .evaluateAll((all) =>
        all.map(
          (one) =>
            one.getAttribute("href") ?? one.getAttribute("aria-label") ?? one.textContent,
        ),
      );
  const inEveryPost = ["/posts/1", "Upvote", "Downvote", "/posts/1#comments", "Share"];
  await page.goto("/");
  await expect(posts(page)).toHaveCount(1);
  expect(await controls()).toEqual([
    "/",
    "Search",
    "/signup",
    "/login",
    "/signup",
    "/login",
    "/",
    "/?sort=new",
    ...inEveryPost,
  ]);

  await signUp(page);
  await expect(posts(page)).toHaveCount(1);
  expect(await controls()).toEqual([
    "/",
    "Search",
    "/submit",
    "Account menu",
    "Menu",
    "/",
    "Resources",
    "https://github.com/Wagiyaaa/readit",
    "/",
    "/?sort=new",
    ...inEveryPost,
  ]);

  const resources = sideMenu(page).getByText("Resources");
  await resources.click();
  await expect(sideMenu(page).getByRole("link", { name: "Source code" })).toBeHidden();
  await resources.click();
  await sideMenu(page).getByRole("link", { name: "Home" }).click();
  await expect(page).toHaveURL("/");
});
