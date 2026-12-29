import type { Page, Route } from "@playwright/test";
import {
  createPostThroughApi,
  expect,
  fillAccountForm,
  logOut,
  signUp,
  test,
  uniqueName,
} from "./helpers";

// See docs/checklists/voting.md for what these protect.

const up = (page: Page) => page.getByRole("button", { name: "Upvote" });
const down = (page: Page) => page.getByRole("button", { name: "Downvote" });
const score = (page: Page) => page.locator(".score");

/** The post in the feed. Its own page has no list, so this can't match there. */
const inFeed = (page: Page, title: string) =>
  page.locator(".posts > li").filter({ hasText: title });

async function openNewPost(page: Page) {
  const username = await signUp(page);
  const title = `Vote on me, ${username}`;
  const id = await createPostThroughApi(page.request, title);
  await page.goto(`/posts/${id}`);
  await expect(score(page)).toHaveText("0 points");
  return { id, title, username };
}

async function expectVote(page: Page, points: string, pressed: "up" | "down" | "none") {
  // Wait for the post's own page, because the feed shows many scores
  await expect(score(page)).toHaveCount(1);
  await expect(score(page)).toHaveText(points);
  await expect(up(page)).toHaveAttribute("aria-pressed", String(pressed === "up"));
  await expect(down(page)).toHaveAttribute("aria-pressed", String(pressed === "down"));
}

/** Holds every vote request until you call `release`, and counts them. */
async function holdVotes(page: Page) {
  const sent: string[] = [];
  let release = () => {};
  const released = new Promise<void>((resolve) => {
    release = resolve;
  });
  await page.route("**/api/posts/*/vote", async (route: Route) => {
    sent.push(route.request().postDataJSON().direction);
    await released;
    await route.continue();
  });
  return { sent, release };
}

test("a vote shows at once, and is still there after a reload", async ({ page }) => {
  await openNewPost(page);
  const held = await holdVotes(page);
  await up(page).click();
  await expectVote(page, "1 point", "up"); // the server hasn't answered yet
  await expect.poll(() => held.sent).toEqual(["up"]);
  const saved = page.waitForResponse("**/api/posts/*/vote");
  held.release();
  await saved;
  await page.reload();
  await expectVote(page, "1 point", "up");
});

test("choosing the same arrow again takes the vote back", async ({ page }) => {
  const { id } = await openNewPost(page);
  await down(page).click();
  await expectVote(page, "-1 point", "down");
  await down(page).click();
  await expectVote(page, "0 points", "none");
  await expect(async () => {
    const post = await (await page.request.get(`/api/posts/${id}`)).json();
    expect([post.score, post["my-vote"]]).toEqual([0, "none"]);
  }).toPass();
});

test("a vote that can't be saved goes back, and says so", async ({ page }) => {
  await openNewPost(page);
  await page.route("**/api/posts/*/vote", (route) => route.abort());
  await up(page).click();
  await expect(page.getByRole("alert")).toContainText("Your vote wasn't saved.");
  await expectVote(page, "0 points", "none");
  await page.unroute("**/api/posts/*/vote");
  await up(page).click();
  await expectVote(page, "1 point", "up");
  await expect(page.getByRole("alert")).toBeHidden();
});

test("quick clicks end on the last choice", async ({ page }) => {
  const { id } = await openNewPost(page);
  const held = await holdVotes(page);
  await up(page).click();
  await down(page).click();
  await up(page).click();
  await down(page).click();
  await expectVote(page, "-1 point", "down");
  await expect.poll(() => held.sent).toEqual(["up"]);
  held.release();
  await expect.poll(() => held.sent).toEqual(["up", "down"]);
  await expect(async () => {
    const post = await (await page.request.get(`/api/posts/${id}`)).json();
    expect([post.score, post["my-vote"]]).toEqual([-1, "down"]);
  }).toPass();
  expect(held.sent).toEqual(["up", "down"]); // the clicks in between were never sent
  await expectVote(page, "-1 point", "down");
});

test("voting when logged out leads to login, then back", async ({ page }) => {
  const { id, username } = await openNewPost(page);
  await logOut(page);
  await page.goto(`/posts/${id}`);
  await up(page).click();
  await expect(page).toHaveURL(/\/login/);
  await fillAccountForm(page, username);
  await page.getByRole("button", { name: "Log in" }).click();
  await expect(page).toHaveURL(`/posts/${id}`);
  await expectVote(page, "0 points", "none");
});

test("an expired login leads to login too", async ({ page }) => {
  await openNewPost(page);
  await page.context().clearCookies();
  await up(page).click();
  await expect(page).toHaveURL(/\/login/);
});

test("the arrows work with a keyboard", async ({ page }) => {
  await openNewPost(page);
  await up(page).focus();
  await page.keyboard.press("Enter");
  await expectVote(page, "1 point", "up");
  await page.keyboard.press("Tab");
  await expect(down(page)).toBeFocused();
  await page.keyboard.press("Space");
  await expectVote(page, "-1 point", "down");
});

test("a vote on the post's page shows in the feed after going back", async ({ page }) => {
  const { title } = await openNewPost(page);
  await page.goto("/?sort=new");
  const card = inFeed(page, title);
  await card.getByRole("link", { name: title }).click();
  await expectVote(page, "0 points", "none");
  await up(page).click();
  await expectVote(page, "1 point", "up");
  await page.goBack();
  await expect(card.locator(".score")).toHaveText("1 point");
  await expect(card.getByRole("button", { name: "Upvote" })).toHaveAttribute(
    "aria-pressed",
    "true",
  );
});

test("a vote in the feed survives opening the post and going back", async ({ page }) => {
  const { title } = await openNewPost(page);
  await page.goto("/?sort=new");
  const card = inFeed(page, title);
  const upvote = card.getByRole("button", { name: "Upvote" });
  const saved = page.waitForResponse("**/api/posts/*/vote");
  await upvote.click();
  await saved;
  for (let visit = 1; visit <= 2; visit++) {
    const loaded = page.waitForResponse(/\/api\/posts\/\d+$/);
    await card.getByRole("link", { name: title }).click();
    await loaded;
    await expectVote(page, "1 point", "up");
    await page.goBack();
    await expect(card.locator(".score")).toHaveText("1 point");
    await expect(upvote).toHaveAttribute("aria-pressed", "true");
  }
});

/** A post with a saved upvote from the person now logged in. */
async function openVotedPost(page: Page) {
  const post = await openNewPost(page);
  const saved = page.waitForResponse("**/api/posts/*/vote");
  await up(page).click();
  await saved;
  const card = inFeed(page, post.title);
  return { ...post, upvote: card.getByRole("button", { name: "Upvote" }) };
}

/**
 * Logging out opens the hot feed. This keeps the post out of it, because loading
 * the post again would correct an old vote by accident.
 */
async function emptyHotFeed(page: Page) {
  await page.route("**/api/feed?sort=hot", (route) =>
    route.fulfill({ json: { posts: [], "next-cursor": null } }),
  );
}

/** Holds the first answer from `url` until you call `release`. */
async function holdFirstAnswer(page: Page, url: string) {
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

test("logging out on the feed clears the votes on screen", async ({ page }) => {
  const { upvote } = await openVotedPost(page);
  await page.goto("/");
  await expect(upvote).toHaveAttribute("aria-pressed", "true");
  await logOut(page);
  await expect(upvote).toHaveAttribute("aria-pressed", "false");
});

test("going back after logging out doesn't show the old votes", async ({ page }) => {
  const { upvote } = await openVotedPost(page);
  await page.goto("/?sort=new");
  await expect(upvote).toHaveAttribute("aria-pressed", "true");
  await emptyHotFeed(page);
  await logOut(page);
  await expect(page.getByText("No posts yet.")).toBeVisible();
  await page.goBack();
  await expect(page).toHaveURL("/?sort=new");
  await expect(upvote).toHaveAttribute("aria-pressed", "false");
});

test("a feed that arrives after logging out isn't remembered", async ({ page }) => {
  const { upvote } = await openVotedPost(page);
  await emptyHotFeed(page);
  const oldFeed = await holdFirstAnswer(page, "**/api/feed?sort=new");
  await page.goto("/?sort=new");
  await oldFeed.arrived();
  await logOut(page);
  await expect(page.getByText("No posts yet.")).toBeVisible();
  await oldFeed.release();
  await page.goBack();
  await expect(upvote).toHaveAttribute("aria-pressed", "false");
});

test("a post that arrives after logging out doesn't bring back its vote", async ({
  page,
}) => {
  const { id, upvote } = await openVotedPost(page);
  const oldPost = await holdFirstAnswer(page, `**/api/posts/${id}`);
  await page.reload();
  await oldPost.arrived();
  // Logging out loads the post again. That answer would correct the old vote by
  // accident, so it never arrives.
  await page.route(`**/api/posts/${id}`, (route) => route.abort());
  // The next feed must still be loading when the old post arrives
  const nextFeed = await holdFirstAnswer(page, "**/api/feed?sort=hot");
  await logOut(page);
  await nextFeed.arrived();
  await oldPost.release();
  await nextFeed.release();
  await expect(upvote).toHaveAttribute("aria-pressed", "false");
});

test("one person's late answer doesn't touch the next person's vote", async ({
  page,
}) => {
  const { id } = await openNewPost(page);
  let release = () => {};
  const released = new Promise<void>((resolve) => {
    release = resolve;
  });
  let count = 0;
  await page.route("**/api/posts/*/vote", async (route) => {
    count++;
    if (count > 1) return released.then(() => route.abort());
    const response = await route.fetch();
    await released;
    await route.fulfill({ response });
  });
  await up(page).click();
  await expect.poll(() => count).toBe(1);
  await logOut(page);

  // Move around inside the page, because a reload would forget everything
  await page.getByRole("link", { name: "Sign up" }).click();
  await fillAccountForm(page, uniqueName());
  await page.getByRole("button", { name: "Sign up" }).click();
  await expect(page.getByRole("button", { name: "Log out" })).toBeVisible();
  await page.locator(`a[href="/posts/${id}"]`).click();
  await expectVote(page, "1 point", "none");
  await up(page).click();
  await expect.poll(() => count).toBe(2);
  release();
  await expect(page.getByRole("alert")).toContainText("Your vote wasn't saved.");
  await expectVote(page, "1 point", "none");
});
