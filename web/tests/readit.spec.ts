import {
  accountMenu,
  createPostThroughApi,
  expect,
  expectNoSidewaysScroll,
  fillAccountForm,
  logOut,
  password,
  scrollToEnd,
  signUp,
  test,
  titles,
  uniqueName,
} from "./helpers";

test("sign up, post, find it in the feed, log out @phone", async ({ page }) => {
  const username = await signUp(page);
  const title = `Hello from ${username} <img src=x>`;

  await page.getByRole("link", { name: "Create", exact: true }).click();
  await page.getByLabel("Community").selectOption("baking");
  await page.getByLabel("Title").fill(title);
  await page.getByLabel("Text").fill("First line\nSecond line");
  await page.getByRole("button", { name: "Post", exact: true }).click();
  await expect(page.getByRole("heading", { name: title })).toBeVisible();
  await expect(page.getByRole("article")).toContainText(`u/${username}`);

  await page.getByRole("link", { name: "readit" }).click();
  await page.getByRole("link", { name: "New", exact: true }).click();
  const card = page.getByRole("article").filter({ hasText: title });
  await expect(card).toContainText("r/baking");
  await expect(card.locator(".post-body")).toHaveText("First line\nSecond line");
  await expect(card).not.toContainText(`u/${username}`);
  await expect(card).toContainText("0 points");

  await page.reload();
  await accountMenu(page).click();
  await expect(page.getByText(username, { exact: true })).toBeVisible();
  await page.keyboard.press("Escape");
  await expect(page.getByText(username, { exact: true })).toBeHidden();
  await logOut(page);
  await expectNoSidewaysScroll(page);
});

test("scrolling shows every post once, even while new ones arrive", async ({
  page,
  playwright,
  baseURL,
}) => {
  await page.goto("/?sort=new");
  await expect(titles(page).first()).toBeVisible();

  const other = await playwright.request.newContext({ baseURL });
  await other.post("/api/users", { data: { username: uniqueName(), password } });
  for (let n = 1; n <= 5; n++) await createPostThroughApi(other, `Arrived late ${n}`);
  await other.dispose();

  await scrollToEnd(page);
  const seen = await titles(page).allTextContents();
  expect(new Set(seen).size).toBe(seen.length);
  const seeds = seen.filter((title) => title.startsWith("Seed post"));
  expect(seeds).toEqual(Array.from({ length: 60 }, (_, n) => `Seed post ${60 - n}`));
});

test("Back returns to the same place in the feed", async ({ page }) => {
  await page.goto("/?sort=new");
  await scrollToEnd(page);
  const link = page.getByRole("link", { name: "Seed post 5", exact: true });
  await link.scrollIntoViewIfNeeded();
  await link.click();
  await expect(page.getByText("Text of post 5", { exact: true })).toBeVisible();
  await page.goBack();
  await expect(link).toBeInViewport();
});

test("logging in returns you to the page you wanted", async ({ page }) => {
  const username = await signUp(page);
  await logOut(page);
  await page.goto("/submit");
  await fillAccountForm(page, username, "the wrong password");
  await page.getByRole("button", { name: "Log in" }).click();
  await expect(page.getByRole("alert")).toHaveText("Wrong username or password.");
  await fillAccountForm(page, username);
  await page.getByRole("button", { name: "Log in" }).click();
  await expect(page.getByRole("heading", { name: "Create a post" })).toBeVisible();
});

test("a login link can't send you to another site", async ({ page }) => {
  await signUp(page);
  await page.goto("/login?next=//example.com");
  await expect(page).toHaveURL("/");
});

test("sign-up explains what to fix", async ({ page }) => {
  await page.goto("/signup");
  await fillAccountForm(page, "seed_user");
  await page.getByRole("button", { name: "Sign up" }).click();
  await expect(page.getByRole("alert")).toHaveText("That username is taken.");
  await fillAccountForm(page, uniqueName(), "short");
  await page.getByRole("button", { name: "Sign up" }).click();
  await expect(page.getByLabel("Password")).toHaveAccessibleDescription(/12/);
  await expect(page.getByLabel("Password")).toHaveAttribute("aria-invalid", "true");
});

test("a failed feed can be tried again", async ({ page }) => {
  await page.route("**/api/feed*", (route) => route.abort());
  await page.goto("/");
  await expect(page.getByRole("alert")).toContainText("Couldn't reach Readit");
  await page.unroute("**/api/feed*");
  await page.getByRole("button", { name: "Try again" }).click();
  await expect(titles(page).first()).toBeVisible();
});

test("posts still show when names can't be loaded", async ({ page }) => {
  await page.route("**/api/feed*", async (route) => {
    const response = await route.fetch();
    const feed = await response.json();
    for (const post of feed.posts) post.community = null;
    await route.fulfill({ response, json: feed });
  });
  await page.route("**/api/posts/*", async (route) => {
    const response = await route.fetch();
    await route.fulfill({ response, json: { ...(await response.json()), author: null } });
  });
  await page.goto("/");
  const first = page.getByRole("article").first();
  await expect(first).toContainText("Community unavailable");
  await first.getByRole("heading").getByRole("link").click();
  await expect(page.locator(".post-full")).toContainText("Author unavailable");
});

test("unknown pages and posts say so", async ({ page }) => {
  for (const address of ["/nothing", "/posts/999999", "/posts/abc"]) {
    await page.goto(address);
    await expect(page.getByText("There's nothing here")).toBeVisible();
  }
});
