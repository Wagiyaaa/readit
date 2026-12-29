import type { Page } from "@playwright/test";
import {
  box,
  expect,
  expectNoSidewaysScroll,
  moreReplies,
  scrollToEnd,
  test,
  titles,
} from "./helpers";

// See docs/checklists/test-data.md, item 12. These run on a site filled by
// add-test-data, on a computer and on a phone. They share it, so they change nothing.

// Opening everything takes a while, so these get three times the usual 30 seconds
test.slow();

type Post = { id: number; title: string; "comment-count": number };

async function allPosts(page: Page) {
  const posts: Post[] = [];
  let cursor: string | null = null;
  do {
    const params: Record<string, string> = cursor ? { cursor } : {};
    const answer = await page.request.get("/api/feed", { params });
    const feed = await answer.json();
    posts.push(...feed.posts);
    cursor = feed["next-cursor"];
  } while (cursor);
  return posts;
}

test("scrolling to the end of the feed shows every post once", async ({ page }) => {
  await page.goto("/");
  await expect(titles(page).first()).toBeVisible();
  await scrollToEnd(page);

  const links = await titles(page)
    .getByRole("link")
    .evaluateAll((all) => all.map((link) => link.getAttribute("href")));
  expect(links).toHaveLength(300);
  expect(links).toEqual((await allPosts(page)).map(({ id }) => `/posts/${id}`));
  await expectNoSidewaysScroll(page);
});

test("the long thread can be opened to its last reply", async ({ page }) => {
  const long = (await allPosts(page)).find((post) => post["comment-count"] === 600);
  await page.goto(`/posts/${long?.id}`);
  const comments = page.locator("li.comment");
  await expect(comments).toHaveCount(200);

  const more = moreReplies(page);
  for (let shown = 200; shown < 600; shown = await comments.count()) {
    await more.first().click();
    // Before the next click, because the answer can take this button away
    await expect.poll(() => comments.count(), { intervals: [50] }).not.toBe(shown);
  }
  await expect(comments).toHaveCount(600);
  await expect(more).toHaveCount(0);
  // The end of a story that goes 26 levels down
  const end = page.getByText("The end. The goose lived for");
  await expect(end).toBeVisible();
  await expectNoSidewaysScroll(page);
  await page.setViewportSize({ width: 320, height: 800 });
  expect((await box(end)).width).toBeGreaterThan(150);
  await expectNoSidewaysScroll(page);
});

test("a misspelled search finds a post", async ({ page }) => {
  await page.goto("/");
  const words = page.getByRole("searchbox", { name: "Search posts" });
  await words.fill("coissants buter");
  await words.press("Enter");
  await expect(
    titles(page)
      .filter({ hasText: /croissants/i })
      .first(),
  ).toBeVisible();
  await expectNoSidewaysScroll(page);
});

test("posts that are hard to show fit the screen", async ({ page }) => {
  const posts = await allPosts(page);
  for (const start of [
    "<b>Bold</b>",
    "Is letsGoOn",
    "I asked everyone",
    "A year of",
    "How do you say",
  ]) {
    const post = posts.find(({ title }) => title.startsWith(start));
    await page.goto(`/posts/${post?.id}`);
    await expect(titles(page)).toHaveText(post?.title ?? "missing");
    await expect(page.locator(".comment-body").first()).toBeVisible();
    await expectNoSidewaysScroll(page);
  }
});
