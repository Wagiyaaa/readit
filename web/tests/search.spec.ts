import type { Page } from "@playwright/test";
import {
  accountMenu,
  createPostThroughApi,
  emptyHotFeed,
  expect,
  fillAccountForm,
  holdFirstAnswer,
  logOut,
  signUp,
  test,
  titles,
} from "./helpers";

// See docs/checklists/search.md for what these protect.

const box = (page: Page) => page.getByRole("searchbox", { name: "Search posts" });
const heading = (page: Page, words: string) =>
  page.getByRole("heading", { name: `Results for “${words}”`, exact: true });

/** A made-up word that is too long to be mistaken for another test's. */
const uniqueWord = () =>
  Array.from({ length: 16 }, () =>
    String.fromCharCode(97 + Math.floor(Math.random() * 26)),
  ).join("");

const addressFor = (words: string) => `/search?${new URLSearchParams({ q: words })}`;

/** Saves a post, and waits until search finds it. Needs someone logged in. */
async function createFindablePost(page: Page, word: string, title = `About ${word}`) {
  const id = await createPostThroughApi(page.request, title, `Text on ${word}`);
  await expect(async () => {
    const answer = await page.request.get(`/api/search?q=${word}`);
    const posts: { id: number }[] = (await answer.json()).posts;
    expect(posts.map((post) => post.id)).toContain(id);
  }).toPass({ timeout: 10_000 });
  return { id, title };
}

async function searchFor(page: Page, words: string) {
  await box(page).fill(words);
  await box(page).press("Enter");
}

const upvote = (page: Page) => page.getByRole("button", { name: "Upvote" });

async function voteUp(page: Page) {
  const saved = page.waitForResponse("**/api/posts/*/vote");
  await upvote(page).click();
  await saved;
  await expect(upvote(page)).toHaveAttribute("aria-pressed", "true");
}

test("searching from any page gives an address that can be shared", async ({
  page,
  browser,
  baseURL,
}) => {
  await signUp(page);
  const word = uniqueWord();
  const { id, title } = await createFindablePost(page, word);
  for (const start of ["/", `/posts/${id}`, "/submit", "/nothing"]) {
    await page.goto(start);
    await searchFor(page, word);
    await expect(heading(page, word)).toBeVisible();
    await expect(titles(page)).toHaveText([title]);
    await expect(page).toHaveURL(addressFor(word));
    await expect(box(page)).toHaveValue(word);
  }
  await page.reload();
  await expect(titles(page)).toHaveText([title]);
  await expect(box(page)).toHaveValue(word);

  const someoneElse = await browser.newPage({ baseURL });
  await someoneElse.goto(page.url());
  await expect(titles(someoneElse)).toHaveText([title]);
  await someoneElse.close();
});

test("results come in pages, which Back returns to", async ({ page }) => {
  await page.goto("/search?q=seed");
  await expect(titles(page)).toHaveCount(25);
  const firstPage = await titles(page).allTextContents();
  await page.getByRole("link", { name: "Next page" }).click();
  await expect(page).toHaveURL("/search?q=seed&page=2");
  await expect(titles(page)).toHaveCount(25);
  const secondPage = await titles(page).allTextContents();
  await page.getByRole("link", { name: "Next page" }).click();
  await expect(titles(page)).toHaveCount(10);
  const lastPage = await titles(page).allTextContents();
  expect(new Set([...firstPage, ...secondPage, ...lastPage]).size).toBe(60);
  await expect(page.getByRole("link", { name: "Next page" })).toBeHidden();

  await page.goBack();
  await expect(titles(page)).toHaveText(secondPage);
  await page.reload();
  await expect(titles(page)).toHaveText(secondPage);
  await page.getByRole("link", { name: "Previous page" }).click();
  await expect(titles(page)).toHaveText(firstPage);
});

test("Back returns to the same place in the results", async ({ page }) => {
  await page.goto("/search?q=seed");
  const link = titles(page).nth(20).getByRole("link");
  await link.scrollIntoViewIfNeeded();
  const title = (await link.textContent()) ?? "";
  await link.click();
  await expect(page.getByRole("heading", { level: 1, name: title })).toBeVisible();
  await page.goBack();
  await expect(heading(page, "seed")).toBeAttached();
  await expect(page.getByRole("link", { name: title, exact: true })).toBeInViewport();
});

test("Back returns to the earlier search and its words", async ({ page }) => {
  await signUp(page);
  const [first, second] = [uniqueWord(), uniqueWord()];
  const firstPost = await createFindablePost(page, first);
  const secondPost = await createFindablePost(page, second);
  await page.goto("/");
  await searchFor(page, first);
  await expect(titles(page)).toHaveText([firstPost.title]);
  await searchFor(page, second);
  await expect(titles(page)).toHaveText([secondPost.title]);
  await box(page).fill("typed, but not searched");
  await page.goBack();
  await expect(heading(page, first)).toBeVisible();
  await expect(titles(page)).toHaveText([firstPost.title]);
  await expect(box(page)).toHaveValue(first);
  await page.goForward();
  await expect(titles(page)).toHaveText([secondPost.title]);
  await expect(box(page)).toHaveValue(second);
  await page.getByRole("link", { name: "readit" }).click();
  await expect(box(page)).toHaveValue("");
});

test("finding nothing says so", async ({ page }) => {
  await page.goto("/");
  await searchFor(page, uniqueWord());
  await expect(page.getByText("No posts match your search.")).toBeVisible();
  await expect(page.getByRole("alert")).toBeHidden();
  await page.goto("/search");
  await expect(page.getByText("Type some words in the box to search.")).toBeVisible();
});

test("search being unavailable says so, and can be tried again", async ({ page }) => {
  await page.route("**/api/search?*", (route) =>
    route.fulfill({
      status: 503,
      json: {
        code: "search-unavailable",
        message: "Search isn't available right now. Try again in a moment.",
      },
    }),
  );
  await page.goto("/search?q=seed");
  await expect(page.getByRole("alert")).toHaveText(
    "Search isn't available right now. Try again in a moment.",
  );
  await expect(page.getByText("No posts match your search.")).toBeHidden();
  await page.unroute("**/api/search?*");
  await page.getByRole("button", { name: "Try again" }).click();
  await expect(titles(page)).toHaveCount(25);
  await expect(page.getByRole("alert")).toBeHidden();
});

test("a late answer to an earlier search isn't shown", async ({ page }) => {
  await signUp(page);
  const word = uniqueWord();
  const { title } = await createFindablePost(page, word);
  const earlier = await holdFirstAnswer(page, /\/api\/search\?q=seed/);
  await page.goto("/");
  await searchFor(page, "seed");
  await earlier.arrived();
  await searchFor(page, word);
  await expect(titles(page)).toHaveText([title]);
  await earlier.release();
  await expect(heading(page, word)).toBeVisible();
  await expect(titles(page)).toHaveText([title]);
});

test("a vote in the results survives opening the post and going back", async ({
  page,
}) => {
  await signUp(page);
  const word = uniqueWord();
  const { title } = await createFindablePost(page, word);
  await page.goto(addressFor(word));
  await voteUp(page);
  await expect(page.locator(".score")).toHaveText("1 point");
  await page.getByRole("link", { name: title }).click();
  await expect(page.getByRole("heading", { level: 1, name: title })).toBeVisible();
  await page.goBack();
  await expect(heading(page, word)).toBeVisible();
  await expect(page.locator(".score")).toHaveText("1 point");
  await expect(upvote(page)).toHaveAttribute("aria-pressed", "true");
});

test("voting in the results when logged out leads to login, then back", async ({
  page,
}) => {
  const username = await signUp(page);
  const word = uniqueWord();
  const { title } = await createFindablePost(page, word);
  await logOut(page);
  await page.goto(addressFor(word));
  await upvote(page).click();
  await expect(page).toHaveURL(/\/login/);
  await fillAccountForm(page, username);
  await page.getByRole("button", { name: "Log in" }).click();
  await expect(page).toHaveURL(addressFor(word));
  await expect(titles(page)).toHaveText([title]);
});

/** A post with a saved upvote from the person now logged in. */
async function createVotedPost(page: Page) {
  await signUp(page);
  const word = uniqueWord();
  const post = await createFindablePost(page, word);
  const saved = await page.request.put(`/api/posts/${post.id}/vote`, {
    data: { direction: "up" },
  });
  expect(saved.status()).toBe(200);
  return { ...post, word };
}

test("going back to the results after logging out doesn't show the old votes", async ({
  page,
}) => {
  const { word } = await createVotedPost(page);
  await page.goto(addressFor(word));
  await expect(upvote(page)).toHaveAttribute("aria-pressed", "true");
  await emptyHotFeed(page);
  await logOut(page);
  await expect(page.getByText("No posts yet.")).toBeVisible();
  await page.goBack();
  await expect(heading(page, word)).toBeVisible();
  await expect(upvote(page)).toHaveAttribute("aria-pressed", "false");
});

test("results that arrive after logging out aren't remembered", async ({ page }) => {
  const { word } = await createVotedPost(page);
  await emptyHotFeed(page);
  const oldResults = await holdFirstAnswer(page, "**/api/search?*");
  await page.goto(addressFor(word));
  await oldResults.arrived();
  await logOut(page);
  await expect(page.getByText("No posts yet.")).toBeVisible();
  await oldResults.release();
  await page.goBack();
  await expect(heading(page, word)).toBeVisible();
  await expect(upvote(page)).toHaveAttribute("aria-pressed", "false");
});

test("the box works with a keyboard and has a name", async ({ page }) => {
  await page.goto("/");
  await expect(page.getByRole("search")).toBeVisible();
  await page.getByRole("link", { name: "readit" }).focus();
  await page.keyboard.press("Tab");
  await expect(box(page)).toBeFocused();
  await page.keyboard.type("seed");
  await page.keyboard.press("Enter");
  await expect(heading(page, "seed")).toBeVisible();
  await expect(box(page)).toBeFocused(); // ready for the next search
  await page.keyboard.press("ControlOrMeta+A");
  await page.keyboard.type("seed post");
  await page.keyboard.press("Tab");
  await expect(page.getByRole("button", { name: "Search" })).toBeFocused();
  await page.keyboard.press("Enter");
  await expect(heading(page, "seed post")).toBeVisible();
});

test("the top bar fits on a phone @phone", async ({ page }) => {
  const expectNoOverflow = async () => {
    const [content, screen] = await page.evaluate(() => [
      document.documentElement.scrollWidth,
      document.documentElement.clientWidth,
    ]);
    expect(content).toBe(screen);
    for (const part of [box(page), page.getByRole("button", { name: "Search" })]) {
      await expect(part).toBeInViewport({ ratio: 1 });
    }
    expect((await box(page).boundingBox())?.width).toBeGreaterThan(150);
  };
  await signUp(page);
  await page.goto(addressFor("a".repeat(200)));
  await expect(page.getByText("No posts match your search.")).toBeVisible();
  await expect(accountMenu(page)).toBeInViewport({ ratio: 1 });
  await expectNoOverflow();
  await logOut(page);
  await expectNoOverflow();
});

test("HTML in posts and in the address shows as text", async ({ page }) => {
  await signUp(page);
  const word = uniqueWord();
  const html = `<img src=x alt=injected><b>${word}</b>`;
  await createFindablePost(page, word, html);
  await page.goto(addressFor(html));
  await expect(heading(page, html)).toBeVisible();
  await expect(titles(page)).toHaveText([html]);
  await expect(page.getByRole("img", { name: "injected" })).toHaveCount(0);
  await expect(page.locator("main b")).toHaveCount(0);
});
