import type { Page, Route } from "@playwright/test";
import { createPostThroughApi, expect, fillAccountForm, signUp, test } from "./helpers";

// See docs/checklists/voting.md for what these protect.

const up = (page: Page) => page.getByRole("button", { name: "Upvote" });
const down = (page: Page) => page.getByRole("button", { name: "Downvote" });
const score = (page: Page) => page.locator(".score");

async function openNewPost(page: Page) {
  const username = await signUp(page);
  const title = `Vote on me, ${username}`;
  const id = await createPostThroughApi(page.request, title);
  await page.goto(`/posts/${id}`);
  await expect(score(page)).toHaveText("0 points");
  return { id, title, username };
}

async function expectVote(page: Page, points: string, pressed: "up" | "down" | "none") {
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
  expect(held.sent).toEqual(["up"]);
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
  expect(held.sent).toEqual(["up"]); // one at a time
  held.release();
  await expect.poll(() => held.sent).toEqual(["up", "down"]);
  await expect(async () => {
    const post = await (await page.request.get(`/api/posts/${id}`)).json();
    expect([post.score, post["my-vote"]]).toEqual([-1, "down"]);
  }).toPass();
  await expectVote(page, "-1 point", "down");
});

test("voting when logged out leads to login, then back", async ({ page }) => {
  const { id, username } = await openNewPost(page);
  await page.getByRole("button", { name: "Log out" }).click();
  await expect(page.getByRole("link", { name: "Log in" })).toBeVisible();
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
  const card = page.getByRole("article").filter({ hasText: title });
  await card.getByRole("link", { name: title }).click();
  await expect(page).toHaveURL(/\/posts\//);
  await up(page).click();
  await expectVote(page, "1 point", "up");
  await page.goBack();
  await expect(card.locator(".score")).toHaveText("1 point");
  await expect(card.getByRole("button", { name: "Upvote" })).toHaveAttribute(
    "aria-pressed",
    "true",
  );
});

test("one person's votes don't show to the next", async ({ page }) => {
  const { title } = await openNewPost(page);
  await page.goto("/?sort=new");
  const upvote = page
    .getByRole("article")
    .filter({ hasText: title })
    .getByRole("button", { name: "Upvote" });
  await upvote.click();
  await expect(upvote).toHaveAttribute("aria-pressed", "true");
  await page.getByRole("button", { name: "Log out" }).click();
  await expect(page.getByRole("link", { name: "Log in" })).toBeVisible();
  await page.goBack(); // the feed as it was, unless we forget it
  await expect(upvote).toHaveAttribute("aria-pressed", "false");
});
