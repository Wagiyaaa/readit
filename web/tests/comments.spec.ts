import type { APIRequestContext, Page } from "@playwright/test";
import {
  createPostThroughApi,
  expect,
  fillAccountForm,
  logOut,
  password,
  signUp,
  test,
  uniqueName,
} from "./helpers";

// See docs/checklists/comments.md for what these protect.

const bodies = (page: Page) => page.locator(".comment-body");

/** A comment with everything below it. The last match is the one that holds the text. */
const comment = (page: Page, text: string) =>
  page.locator("li.comment").filter({ hasText: text }).last();

/** A comment's own button. Those of its replies come later. */
const button = (page: Page, text: string, name: string) =>
  comment(page, text).getByRole("button", { name, exact: true }).first();

const moreReplies = (page: Page) => page.getByRole("button", { name: /^More replies/ });

async function writeThroughApi(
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

/**
 * Writes "Reply 1", "Reply 2" and so on, ten at a time because there can be hundreds.
 * Returns them in the order they were saved, which is how Best shows them.
 */
async function writeMany(
  request: APIRequestContext,
  postId: number,
  name: string,
  count: number,
  parentId?: number,
) {
  const saved: { id: number; text: string }[] = [];
  let next = 1;
  async function writeSome() {
    while (next <= count) {
      const text = `${name} ${next++}`;
      saved.push({ id: await writeThroughApi(request, postId, text, parentId), text });
    }
  }
  await Promise.all(Array.from({ length: 10 }, writeSome));
  return saved.sort((a, b) => a.id - b.id).map(({ text }) => text);
}

/** A new post by a new user, who stays logged in. */
async function newPost(page: Page) {
  const username = await signUp(page);
  const title = `Discuss this, ${username}`;
  const id = await createPostThroughApi(page.request, title);
  return { id, title, username };
}

async function writeOnPage(page: Page, text: string) {
  await page.getByLabel("Add a comment").fill(text);
  await page.getByRole("button", { name: "Comment", exact: true }).click();
}

async function replyOnPage(page: Page, to: string, text: string) {
  await button(page, to, "Reply").click();
  await page.getByLabel("Your reply").fill(text);
  await page.getByRole("button", { name: "Post reply" }).click();
}

async function expectVote(page: Page, text: string, points: string, pressed: string) {
  const item = comment(page, text);
  await expect(item.locator(".score").first()).toHaveText(points);
  for (const [name, direction] of [
    ["Upvote", "up"],
    ["Downvote", "down"],
  ] as const) {
    await expect(button(page, text, name)).toHaveAttribute(
      "aria-pressed",
      String(pressed === direction),
    );
  }
  await expect(item).toBeVisible();
}

const sidewaysScroll = (page: Page) =>
  page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  );

test("a comment and a reply appear in place, and are there after a reload", async ({
  page,
}) => {
  const { id, username } = await newPost(page);
  await writeThroughApi(page.request, id, "Already here");
  await page.goto(`/posts/${id}`);
  await expect(bodies(page)).toHaveText(["Already here"]);
  await page.evaluate(() => {
    document.body.dataset.sameVisit = "yes";
  });

  await writeOnPage(page, "Brand new");
  await expect(bodies(page)).toHaveText(["Brand new", "Already here"]);
  await expect(page.getByLabel("Add a comment")).toHaveValue("");
  await replyOnPage(page, "Already here", "An answer");
  await expect(bodies(page)).toHaveText(["Brand new", "Already here", "An answer"]);
  await expect(comment(page, "Already here")).toContainText("An answer");
  await expect(comment(page, "Brand new")).not.toContainText("An answer");
  await expect(page.getByLabel("Your reply")).toBeHidden();
  await expect(comment(page, "An answer")).toContainText(username);
  await expect(page.getByRole("heading", { name: "3 comments" })).toBeVisible();
  await expect(page.locator("body")).toHaveAttribute("data-same-visit", "yes");

  await page.reload();
  await expect(bodies(page)).toHaveText(["Already here", "An answer", "Brand new"]);
  await expect(comment(page, "Already here")).toContainText("An answer");
});

test("a new comment in a very large thread can be reached after a reload", async ({
  page,
}) => {
  const { id } = await newPost(page);
  const others = await writeMany(page.request, id, "Other", 201);
  await page.goto(`/posts/${id}`);
  await expect(bodies(page)).toHaveCount(200);
  await writeOnPage(page, "Brand new");
  await expect(bodies(page).first()).toHaveText("Brand new");

  await page.reload();
  await expect(bodies(page)).toHaveText(others.slice(0, 200));
  await moreReplies(page).click();
  await expect(bodies(page)).toHaveText([...others, "Brand new"]);
  await expect(moreReplies(page)).toHaveCount(0);
});

test("if saving fails, the text stays in the box", async ({ page }) => {
  const { id } = await newPost(page);
  await writeThroughApi(page.request, id, "Already here");
  await page.goto(`/posts/${id}`);
  await page.route("**/api/posts/*/comments", (route) => route.abort());
  await writeOnPage(page, "Precious words");
  await expect(page.getByRole("alert")).toContainText("Your comment wasn't saved.");
  await expect(page.getByLabel("Add a comment")).toHaveValue("Precious words");
  await page.unroute("**/api/posts/*/comments");
  await page.getByRole("button", { name: "Comment", exact: true }).click();
  await expect(bodies(page)).toHaveText(["Precious words", "Already here"]);
  await expect(page.getByRole("alert")).toBeHidden();

  await page.route("**/api/posts/*/comments", (route) => route.abort());
  await replyOnPage(page, "Already here", "Precious reply");
  await expect(page.getByRole("alert")).toContainText("Your comment wasn't saved.");
  await expect(page.getByLabel("Your reply")).toHaveValue("Precious reply");
});

test("an expired login doesn't lose the text", async ({ page }) => {
  const { id } = await newPost(page);
  await page.goto(`/posts/${id}`);
  await expect(page.getByText("No comments yet.")).toBeVisible();
  await page.context().clearCookies();
  await writeOnPage(page, "Precious words");
  await expect(page.getByRole("alert")).toContainText("Log in first.");
  await expect(page.getByLabel("Add a comment")).toHaveValue("Precious words");
  await expect(page.getByRole("link", { name: /^Log in/ })).toHaveAttribute(
    "target",
    "_blank",
  );
});

test("a blank comment is refused, with the reason", async ({ page }) => {
  const { id } = await newPost(page);
  await page.goto(`/posts/${id}`);
  await writeOnPage(page, "   ");
  await expect(page.getByRole("alert")).toContainText("Must not be blank");
});

test("writing when logged out leads to login, then back", async ({ page }) => {
  const { id, username } = await newPost(page);
  await writeThroughApi(page.request, id, "Already here");
  await page.goto("/");
  const waysToWrite = [
    () => button(page, "Already here", "Reply").click(),
    () => page.getByRole("link", { name: "Log in to comment" }).click(),
  ];
  for (const write of waysToWrite) {
    await logOut(page);
    await page.goto(`/posts/${id}?sort=new`);
    await write();
    await expect(page).toHaveURL(/\/login/);
    await fillAccountForm(page, username);
    await page.getByRole("button", { name: "Log in" }).click();
    await expect(page.getByLabel("Add a comment")).toBeVisible();
    await expect(page).toHaveURL(`/posts/${id}?sort=new`);
    await expect(bodies(page)).toHaveText(["Already here"]);
  }
});

test("a thread can be collapsed and opened again", async ({ page }) => {
  const { id, username } = await newPost(page);
  const parent = await writeThroughApi(page.request, id, "Parent");
  await writeThroughApi(page.request, id, "Child", parent);
  await writeThroughApi(page.request, id, "Neighbour");
  await page.goto(`/posts/${id}`);
  // The name stays the same, and the state is announced with it
  const toggle = button(page, "Parent", `Comment by ${username}`);

  async function expectOpen(open: boolean) {
    await expect(toggle).toHaveAttribute("aria-expanded", String(open));
    await expect(page.getByText("Parent", { exact: true })).toBeVisible({
      visible: open,
    });
    await expect(page.getByText("Child", { exact: true })).toBeVisible({ visible: open });
    await expect(page.getByText("Neighbour", { exact: true })).toBeVisible();
  }

  await expectOpen(true);
  await toggle.click();
  await expectOpen(false);
  await toggle.click();
  await expectOpen(true);
  await toggle.focus();
  await page.keyboard.press("Enter");
  await expectOpen(false);
  await page.keyboard.press("Space");
  await expectOpen(true);
});

test("collapsing a thread keeps the reply being written", async ({ page }) => {
  const { id, username } = await newPost(page);
  await writeThroughApi(page.request, id, "Parent");
  await page.goto(`/posts/${id}`);
  await button(page, "Parent", "Reply").click();
  await page.getByLabel("Your reply").fill("Half a thought");
  const toggle = button(page, "Parent", `Comment by ${username}`);
  await toggle.click();
  await expect(page.getByLabel("Your reply")).toBeHidden();
  await toggle.click();
  await expect(page.getByLabel("Your reply")).toHaveValue("Half a thought");
});

test("More replies puts hidden replies in place, also after writing one", async ({
  page,
}) => {
  const { id } = await newPost(page);
  const parent = await writeThroughApi(page.request, id, "Parent");
  await writeThroughApi(page.request, id, "Neighbour");
  const replies = await writeMany(page.request, id, "Reply", 205, parent);
  await page.goto(`/posts/${id}`);
  // Of the 200 shown, one is the parent and one the neighbour
  await expect(bodies(page)).toHaveText([
    "Parent",
    ...replies.slice(0, 198),
    "Neighbour",
  ]);
  await replyOnPage(page, "Parent", "Written here");
  await expect(bodies(page).nth(1)).toHaveText("Written here");

  await moreReplies(page).click();
  await expect(bodies(page)).toHaveText([
    "Parent",
    "Written here",
    ...replies,
    "Neighbour",
  ]);
  await expect(moreReplies(page)).toHaveCount(0);
  await expect(comment(page, "Parent")).toContainText(replies.at(-1) ?? "");
});

test("More replies reaches old comments below a very busy new one", async ({ page }) => {
  const { id } = await newPost(page);
  const old = await writeMany(page.request, id, "Old", 50);
  const busy = await writeThroughApi(page.request, id, "Busy");
  const replies = await writeMany(page.request, id, "Reply", 250, busy);
  const newestFirst = (texts: string[]) => [...texts].reverse();

  await page.goto(`/posts/${id}?sort=new`);
  await expect(bodies(page)).toHaveText(["Busy", ...newestFirst(replies).slice(0, 199)]);
  await writeOnPage(page, "Written here");
  await expect(bodies(page).first()).toHaveText("Written here");

  // The first answer repeats the busy comment, so the page must ask again by itself
  await page.getByRole("button", { name: "More replies (50)" }).click();
  await expect(comment(page, old[0] ?? "")).toBeVisible();
  await expect(page.getByRole("button", { name: "More replies (50)" })).toHaveCount(0);
  await moreReplies(page).click();
  await expect(moreReplies(page)).toHaveCount(0);
  await expect(bodies(page)).toHaveText([
    "Written here",
    "Busy",
    ...newestFirst(replies),
    ...newestFirst(old),
  ]);
});

test("replies to a comment written here can be reached", async ({ page }) => {
  const { id } = await newPost(page);
  const others = await writeMany(page.request, id, "Other", 201);
  await page.goto(`/posts/${id}`);
  await expect(bodies(page)).toHaveCount(200);
  const written = page.waitForResponse(
    (answer) => answer.url().endsWith("/comments") && answer.status() === 201,
  );
  await writeOnPage(page, "Written here");
  const parent = (await (await written).json()).id;
  await expect(bodies(page).first()).toHaveText("Written here");
  // More answers than fit, before the list brings our own comment
  const answers = await writeMany(page.request, id, "Answer", 200, parent);

  await moreReplies(page).click();
  await expect(comment(page, "Written here")).toContainText(answers[197] ?? "");
  await page.getByRole("button", { name: "More replies (2)" }).click();
  await expect(bodies(page)).toHaveText(["Written here", ...answers, ...others]);
  await expect(moreReplies(page)).toHaveCount(0);
});

test("if more replies can't be loaded, you can try again", async ({ page }) => {
  const { id } = await newPost(page);
  const others = await writeMany(page.request, id, "Other", 201);
  await page.goto(`/posts/${id}`);
  await expect(bodies(page)).toHaveCount(200);
  await page.route("**/comments?*", (route) => route.abort());
  await moreReplies(page).click();
  await expect(page.getByRole("alert")).toContainText("Couldn't reach Readit");
  await page.unroute("**/comments?*");
  await moreReplies(page).click();
  await expect(bodies(page)).toHaveText(others);
  await expect(page.getByRole("alert")).toBeHidden();
});

test("if the comments can't be loaded, you can try again", async ({ page }) => {
  const { id } = await newPost(page);
  await writeThroughApi(page.request, id, "Already here");
  await page.route("**/comments?*", (route) => route.abort());
  await page.goto(`/posts/${id}`);
  await expect(page.getByRole("alert")).toContainText("Couldn't reach Readit");
  await page.unroute("**/comments?*");
  await page.getByRole("button", { name: "Try again" }).click();
  await expect(bodies(page)).toHaveText(["Already here"]);
});

test("changing the order survives a reload and Back", async ({ page }) => {
  const { id } = await newPost(page);
  const first = await writeThroughApi(page.request, id, "First");
  await writeThroughApi(page.request, id, "Second");
  const third = await writeThroughApi(page.request, id, "Third");
  await page.request.put(`/api/comments/${first}/vote`, { data: { direction: "down" } });
  await page.request.put(`/api/comments/${third}/vote`, { data: { direction: "up" } });
  const link = (name: string) =>
    page.getByLabel("Sort comments").getByRole("link", { name });

  await page.goto(`/posts/${id}`);
  await expect(bodies(page)).toHaveText(["Third", "Second", "First"]);
  await expect(link("Best")).toHaveAttribute("aria-current", "page");
  await writeOnPage(page, "Fourth");
  await expect(bodies(page).first()).toHaveText("Fourth");

  await link("Top").click();
  await expect(bodies(page)).toHaveText(["Third", "Second", "Fourth", "First"]);
  await link("New").click();
  await expect(bodies(page)).toHaveText(["Fourth", "Third", "Second", "First"]);
  await link("Top").click();
  await expect(bodies(page)).toHaveText(["Third", "Second", "Fourth", "First"]);
  await page.reload();
  await expect(bodies(page)).toHaveText(["Third", "Second", "Fourth", "First"]);
  await expect(link("Top")).toHaveAttribute("aria-current", "page");

  await page.getByRole("link", { name: "readit" }).click();
  await expect(page.locator(".posts > li").first()).toBeVisible();
  await page.goBack();
  await expect(bodies(page)).toHaveText(["Third", "Second", "Fourth", "First"]);
  await expect(link("Top")).toHaveAttribute("aria-current", "page");
});

test("a late answer in the old order isn't used", async ({ page }) => {
  const { id } = await newPost(page);
  await writeThroughApi(page.request, id, "First");
  await writeThroughApi(page.request, id, "Second");
  const release: Record<string, () => void> = {};
  const arrived: string[] = [];
  await page.route("**/comments?*", async (route) => {
    const sort = new URL(route.request().url()).searchParams.get("sort") ?? "";
    const response = await route.fetch();
    const released = new Promise<void>((resolve) => {
      release[sort] = resolve;
    });
    arrived.push(sort);
    await released;
    await route.fulfill({ response });
  });
  await page.goto(`/posts/${id}`);
  await expect.poll(() => arrived).toEqual(["best"]);
  await page.getByLabel("Sort comments").getByRole("link", { name: "New" }).click();
  await expect.poll(() => arrived).toEqual(["best", "new"]);

  const late = page.waitForResponse(/sort=best/);
  release.best?.();
  await (await late).finished();
  await page.waitForTimeout(300); // time to use the answer, right or wrong
  await expect(page.getByText("Loading comments…")).toBeVisible();
  release.new?.();
  await expect(bodies(page)).toHaveText(["Second", "First"]);
});

test("a comment saved while the order changes still appears", async ({ page }) => {
  const { id } = await newPost(page);
  await writeThroughApi(page.request, id, "Already here");
  await page.goto(`/posts/${id}`);
  await expect(bodies(page)).toHaveText(["Already here"]);
  let release = () => {};
  const released = new Promise<void>((resolve) => {
    release = resolve;
  });
  await page.route("**/api/posts/*/comments", async (route) => {
    await released;
    await route.continue();
  });
  await writeOnPage(page, "Slow words");
  await page.getByLabel("Sort comments").getByRole("link", { name: "Top" }).click();
  await expect(page).toHaveURL(/sort=top/);
  await expect(bodies(page)).toHaveText(["Already here"]);
  release();
  await expect(bodies(page)).toHaveText(["Slow words", "Already here"]);
});

test("deleting asks first, and keeps the replies", async ({
  page,
  playwright,
  baseURL,
}) => {
  const { id } = await newPost(page);
  const parent = await writeThroughApi(page.request, id, "My secret");
  const other = await playwright.request.newContext({ baseURL });
  await other.post("/api/users", { data: { username: uniqueName(), password } });
  await writeThroughApi(other, id, "Someone else's reply", parent);
  await other.dispose();
  await page.goto(`/posts/${id}`);
  await expect(bodies(page)).toHaveText(["My secret", "Someone else's reply"]);
  await expect(page.getByRole("button", { name: "Delete", exact: true })).toHaveCount(1);
  await expect(
    comment(page, "Someone else's reply").getByRole("button", {
      name: "Delete",
      exact: true,
    }),
  ).toHaveCount(0);

  const questions: string[] = [];
  let answer = false;
  page.on("dialog", (dialog) => {
    questions.push(dialog.message());
    return answer ? dialog.accept() : dialog.dismiss();
  });
  const requests: string[] = [];
  page.on("request", (request) => requests.push(request.method()));
  await button(page, "My secret", "Delete").click();
  expect(questions).toHaveLength(1);
  await page.waitForTimeout(300); // time to delete it, if it wrongly did
  expect(requests).not.toContain("DELETE");
  await expect(bodies(page)).toHaveText(["My secret", "Someone else's reply"]);

  answer = true;
  await button(page, "My secret", "Delete").click();
  const deleted = comment(page, "[deleted]");
  for (const visit of ["now", "after a reload"]) {
    await expect(deleted, visit).toContainText("Someone else's reply");
    await expect(bodies(page)).toHaveText(["Someone else's reply"]);
    await expect(page.getByText("My secret")).toHaveCount(0);
    await expect(page.getByRole("button", { name: "Delete", exact: true })).toHaveCount(
      0,
    );
    await expect(page.getByRole("button", { name: "Reply" })).toHaveCount(1);
    if (visit === "now") await page.reload();
  }
});

test("if deleting fails, the comment stays and a message appears", async ({ page }) => {
  const { id } = await newPost(page);
  await writeThroughApi(page.request, id, "Still here");
  await page.goto(`/posts/${id}`);
  await page.route("**/api/comments/*", (route) => route.abort());
  page.on("dialog", (dialog) => dialog.accept());
  await button(page, "Still here", "Delete").click();
  await expect(page.getByRole("alert")).toContainText("Couldn't reach Readit");
  await expect(bodies(page)).toHaveText(["Still here"]);
});

/** A post with one comment, and every vote on it held until you call `release`. */
async function openCommentWithHeldVotes(page: Page) {
  const { id } = await newPost(page);
  const commentId = await writeThroughApi(page.request, id, "Vote on me");
  await page.goto(`/posts/${id}`);
  await expectVote(page, "Vote on me", "0 points", "none");
  const sent: string[] = [];
  let release = () => {};
  const released = new Promise<void>((resolve) => {
    release = resolve;
  });
  await page.route(`**/api/comments/${commentId}/vote`, async (route) => {
    sent.push(route.request().postDataJSON().direction);
    await released;
    await route.continue();
  });
  return { id, sent, release };
}

test("quick comment votes show at once, and end on the last choice", async ({ page }) => {
  const { sent, release } = await openCommentWithHeldVotes(page);
  await button(page, "Vote on me", "Upvote").click();
  await expectVote(page, "Vote on me", "1 point", "up");
  await button(page, "Vote on me", "Downvote").click();
  await expectVote(page, "Vote on me", "-1 point", "down");
  await expect.poll(() => sent).toEqual(["up"]);
  const lastSaved = page.waitForResponse(
    (answer) => answer.request().postData()?.includes("down") ?? false,
  );
  release();
  await lastSaved;
  expect(sent).toEqual(["up", "down"]);
  await expectVote(page, "Vote on me", "-1 point", "down");
  await page.reload();
  await expectVote(page, "Vote on me", "-1 point", "down");
});

test("a comment vote that can't be saved goes back, and says so", async ({ page }) => {
  const { id } = await newPost(page);
  await writeThroughApi(page.request, id, "Vote on me");
  await page.goto(`/posts/${id}`);
  await page.route("**/api/comments/*/vote", (route) => route.abort());
  await button(page, "Vote on me", "Upvote").click();
  await expect(comment(page, "Vote on me").getByRole("alert")).toContainText(
    "Your vote wasn't saved.",
  );
  await expectVote(page, "Vote on me", "0 points", "none");
});

test("comment votes are gone after logging out", async ({ page }) => {
  const { id, sent } = await openCommentWithHeldVotes(page);
  await button(page, "Vote on me", "Upvote").click();
  await expectVote(page, "Vote on me", "1 point", "up");
  // The vote is still being sent, so no newer score may replace it
  await expect.poll(() => sent).toEqual(["up"]);
  await logOut(page);
  await expect(page.getByLabel("Sort posts")).toBeVisible();
  await page.goBack();
  await expect(page).toHaveURL(`/posts/${id}`);
  await expect(page.getByRole("link", { name: "Log in to comment" })).toBeVisible();
  await expectVote(page, "Vote on me", "0 points", "none");
});

test("a vote on a comment doesn't change the post with the same id", async ({ page }) => {
  const { id } = await newPost(page);
  await writeThroughApi(page.request, id, "Same number");
  // Real ids differ here, so tell the page that they are the same
  await page.route("**/comments?*", async (route) => {
    const response = await route.fetch();
    const answer = await response.json();
    answer.comments[0].id = id;
    await route.fulfill({ response, json: answer });
  });
  const voted: string[] = [];
  await page.route("**/vote", (route) => {
    voted.push(new URL(route.request().url()).pathname);
    const { direction } = route.request().postDataJSON();
    return route.fulfill({
      json: { score: direction === "up" ? 1 : -1, "my-vote": direction },
    });
  });
  await page.goto(`/posts/${id}`);
  const post = page.locator("article.post");
  await expectVote(page, "Same number", "0 points", "none");

  const saved = page.waitForResponse("**/vote");
  await button(page, "Same number", "Upvote").click();
  await saved;
  await expectVote(page, "Same number", "1 point", "up");
  await expect(post.locator(".score")).toHaveText("0 points");
  await expect(post.getByRole("button", { name: "Upvote" })).toHaveAttribute(
    "aria-pressed",
    "false",
  );
  await post.getByRole("button", { name: "Downvote" }).click();
  await expect(post.getByRole("button", { name: "Downvote" })).toBeVisible();
  await expect
    .poll(() => voted)
    .toEqual([`/api/comments/${id}/vote`, `/api/posts/${id}/vote`]);
  await expectVote(page, "Same number", "1 point", "up");
});

test("HTML in a comment shows as text", async ({ page }) => {
  const { id } = await newPost(page);
  const html = `<img src=x onerror="document.title='broken'"><b>bold</b>`;
  await page.goto(`/posts/${id}`);
  await writeOnPage(page, html);
  await expect(bodies(page)).toHaveText([html]);
  await page.reload();
  await expect(bodies(page)).toHaveText([html]);
  await expect(page.locator(".comments img, .comments b")).toHaveCount(0);
});

test("a thread 25 levels deep fits on a phone @phone", async ({ page }) => {
  const { id } = await newPost(page);
  const levels = Array.from({ length: 25 }, (_, n) => `Level ${n + 1}`);
  let above: number | undefined;
  for (const text of levels) {
    above = await writeThroughApi(
      page.request,
      id,
      `${text} ${"wide".repeat(50)}`,
      above,
    );
  }
  const pageWidth = page.viewportSize()?.width ?? 0;
  for (const width of [pageWidth, 320]) {
    await page.setViewportSize({ width, height: 800 });
    await page.goto(`/posts/${id}`);
    await expect(bodies(page)).toHaveCount(10);
    await moreReplies(page).click();
    await expect(bodies(page)).toHaveCount(20);
    await moreReplies(page).click();
    await expect(bodies(page)).toHaveCount(25);
    await button(page, "Level 25", "Reply").click();
    await expect(page.getByLabel("Your reply")).toBeVisible();
    expect(await sidewaysScroll(page)).toBe(0);

    const left = await bodies(page).evaluateAll((texts) =>
      texts.map((text) => text.getBoundingClientRect().left),
    );
    for (let n = 1; n < 10; n++) {
      expect(left[n], `level ${n + 1}`).toBeGreaterThan(left[n - 1] ?? 0);
    }
    expect(left.slice(10)).toEqual(Array(15).fill(left[9]));
    const narrowest = await bodies(page)
      .last()
      .evaluate((text) => text.getBoundingClientRect().width);
    expect(narrowest).toBeGreaterThan(150);
  }
});

test("the feed shows the number of comments, also after writing one", async ({
  page,
}) => {
  const { id, title } = await newPost(page);
  await page.goto("/?sort=new");
  const card = page.locator(".posts > li").filter({ hasText: title });
  await expect(card.getByRole("link", { name: "0 comments" })).toBeVisible();
  await writeThroughApi(page.request, id, "First");
  await page.reload();
  await card.getByRole("link", { name: "1 comment", exact: true }).click();
  await expect(page.getByRole("heading", { name: title })).toBeVisible();
  await expect(page).toHaveURL(`/posts/${id}#comments`);
  await expect(bodies(page)).toHaveText(["First"]);
  await writeOnPage(page, "Second");
  await expect(page.getByRole("heading", { name: "2 comments" })).toBeVisible();
  await page.goBack();
  await expect(card.getByRole("link", { name: "2 comments" })).toBeVisible();
});
