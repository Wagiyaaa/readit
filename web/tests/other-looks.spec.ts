import type { Page } from "@playwright/test";
import {
  box,
  createPostThroughApi,
  expect,
  expectBackground,
  expectBox,
  expectNoSidewaysScroll,
  faintTexts,
  fillAccountForm,
  formWith,
  holdFirstAnswer,
  moreReplies,
  signUp,
  tabUntil,
  test,
  titles,
  uniqueName,
  writeThroughApi,
} from "./helpers";

// See docs/checklists/other-looks.md for what these protect. The sizes and colours are
// the ones in DESIGN.md.

/** A comment by its text, without its replies. */
const own = (page: Page, text: string) =>
  page
    .locator(".comment-own")
    .filter({ has: page.locator(".comment-body").getByText(text, { exact: true }) });

const foldButton = (page: Page, text: string) =>
  own(page, text).getByRole("button", { name: /^Comment by/ });

/** A thread three levels deep, and a comment without replies. */
async function openThread(page: Page) {
  const username = await signUp(page);
  const id = await createPostThroughApi(page.request, `Bread, ${username}?`, "Help.");
  const parent = await writeThroughApi(page.request, id, "Parent");
  const child = await writeThroughApi(page.request, id, "Child", parent);
  await writeThroughApi(page.request, id, "Grandchild", child);
  await writeThroughApi(page.request, id, "Second child", parent);
  await writeThroughApi(page.request, id, "Neighbour");
  await page.goto(`/posts/${id}`);
  await expect(own(page, "Neighbour")).toBeVisible();
  return { id, username };
}

async function middle(part: Parameters<typeof box>[0]) {
  const { x, y, width, height } = await box(part);
  return { x: x + width / 2, y: y + height / 2 };
}

test("the sizes and dark colours of a thread are Reddit's", async ({ page }) => {
  await page.emulateMedia({ colorScheme: "dark" });
  await page.setViewportSize({ width: 1876, height: 946 });
  await openThread(page);
  for (const width of [1437, 1876]) {
    await page.setViewportSize({ width, height: 946 });
    const { x, y } = await box(page.locator("#comments"));
    await expect(titles(page)).toHaveCSS("font-size", "24px");
    await expect(titles(page)).toHaveCSS("line-height", "30px");
    await expectBox(titles(page), { x, width: 732 });
    const back = page.getByRole("button", { name: "Back" });
    const atSide = width >= 1480;
    await expectBox(back, { x: atSide ? x - 40 : x, width: 32, height: 32 });
    await expectBox(page.locator(".post-meta .picture"), {
      x: atSide ? x : x + 40,
      width: 32,
      height: 32,
    });
    await expectBox(page.locator("#comments"), { width: 732 });
    await expectBox(page.locator(".about"), { x: x + 732 + 24, width: 316 });
    await expectBox(page.locator(".comment-box"), {
      x,
      y: y + 16,
      width: 732,
      height: 42,
    });
    await expectBox(own(page, "Parent").locator(".picture"), {
      x,
      y: y + 16 + 112,
      width: 32,
      height: 32,
    });
    for (const [text, level] of [
      ["Parent", 0],
      ["Child", 1],
      ["Grandchild", 2],
    ] as const) {
      const left = x + 32 * level;
      await expectBox(own(page, text).locator(".picture"), { x: left });
      await expectBox(own(page, text).locator(".comment-body"), { x: left + 40 });
    }
    const [parent, child] = [
      await box(own(page, "Parent").locator(".picture")),
      await box(own(page, "Child").locator(".picture")),
    ];
    expect(Math.abs(child.y - parent.y - 96)).toBeLessThanOrEqual(2);
  }

  const parent = own(page, "Parent");
  const colours = [
    [page.locator(".post-author"), "rgb(183, 202, 212)"],
    [page.locator(".comment-box textarea"), "rgb(238, 241, 243)"],
    [parent.locator("strong"), "rgb(238, 241, 243)"],
    [parent.locator("time"), "rgb(139, 162, 173)"],
    [parent.locator(".comment-body"), "rgb(183, 202, 212)"],
    [parent.locator(".score"), "rgb(139, 162, 173)"],
    [parent.getByRole("button", { name: "Reply" }), "rgb(139, 162, 173)"],
    [foldButton(page, "Parent").locator(".icon"), "rgb(238, 241, 243)"],
  ] as const;
  for (const [part, colour] of colours) await expect(part).toHaveCSS("color", colour);
  await expectBackground(parent.locator(".votes"), "rgba(0, 0, 0, 0)");
  await expect(page.locator(".comment-box")).toHaveCSS(
    "border",
    "1px solid rgb(62, 65, 66)",
  );
  await expect(parent.locator(".comment-body")).toHaveCSS("line-height", "20px");
  expect(
    await page
      .getByLabel("Add a comment")
      .evaluate((input) => getComputedStyle(input, "::placeholder").color),
  ).toBe("rgb(135, 138, 140)");
});

test("lines join a comment to its replies, with the fold button on them", async ({
  page,
}) => {
  await page.emulateMedia({ colorScheme: "dark" });
  await openThread(page);
  const parent = own(page, "Parent");
  const picture = await middle(parent.locator(".picture"));
  const fold = await middle(foldButton(page, "Parent"));
  const upvote = await middle(parent.getByRole("button", { name: "Upvote" }));
  expect(Math.abs(fold.x - picture.x)).toBeLessThanOrEqual(1);
  expect(Math.abs(fold.y - upvote.y)).toBeLessThanOrEqual(1);

  /** The curve from the line above to a comment. */
  const curveTo = (text: string) =>
    own(page, text).evaluate((element) => {
      const item = element.parentElement ?? element;
      const style = getComputedStyle(item, "::before");
      return {
        content: style.content,
        x: item.getBoundingClientRect().left + Number.parseFloat(style.left),
        colour: style.borderBottomColor,
        radius: style.borderBottomLeftRadius,
      };
    });
  for (const reply of ["Child", "Second child"]) {
    const curve = await curveTo(reply);
    expect(curve).toMatchObject({
      content: '""',
      colour: "rgb(48, 48, 48)",
      radius: "12px",
    });
    expect(Math.abs(curve.x - picture.x)).toBeLessThanOrEqual(1);
  }
  for (const text of ["Neighbour", "Grandchild", "Second child"]) {
    await expect(foldButton(page, text)).toHaveCount(0);
    expect(
      await own(page, text).evaluate(
        (part) => getComputedStyle(part, "::before").content,
      ),
    ).toBe("none");
  }
  expect((await curveTo("Neighbour")).content).toBe("none");
});

test("folding keeps the comment's line, with how many replies are hidden", async ({
  page,
}) => {
  const { username } = await openThread(page);
  const fold = page.getByRole("button", { name: `Comment by ${username}` }).first();
  await fold.click();
  const folded = page.locator(".comment-own").first();
  await expect(folded).toContainText(username);
  await expect(folded).toContainText("3 replies hidden");
  await expect(own(page, "Child")).toBeHidden();
  await expect(own(page, "Neighbour")).toBeVisible();
  await fold.click();
  await expect(own(page, "Grandchild")).toBeVisible();
  await expect(folded).not.toContainText("hidden");
});

test("more replies sits on the line, and folding counts them", async ({ page }) => {
  const { id } = await openThread(page);
  await page.route("**/comments?*", async (route) => {
    const response = await route.fetch();
    const answer = await response.json();
    answer.comments[0]["hidden-replies"] = 7;
    await route.fulfill({ response, json: answer });
  });
  await page.goto(`/posts/${id}`);
  await expect(moreReplies(page)).toHaveText("7 more replies");
  const plus = await middle(moreReplies(page).locator(".icon"));
  const sibling = await middle(own(page, "Second child").locator(".picture"));
  expect(Math.abs(plus.x - sibling.x)).toBeLessThanOrEqual(1);
  await foldButton(page, "Parent").click();
  await expect(page.locator(".comment-own").first()).toContainText("10 replies hidden");
});

test("the comment box opens when used, and Cancel asks before losing text", async ({
  page,
}) => {
  await openThread(page);
  const questions: string[] = [];
  let answer = false;
  page.on("dialog", (dialog) => {
    questions.push(dialog.message());
    return answer ? dialog.accept() : dialog.dismiss();
  });
  const openBox = {
    "Add a comment": () => page.getByLabel("Add a comment").click(),
    "Your reply": () => own(page, "Child").getByRole("button", { name: "Reply" }).click(),
  };
  await expect(page.getByRole("button", { name: "Cancel" })).toHaveCount(0);
  for (const [label, open] of Object.entries(openBox)) {
    questions.length = 0;
    answer = false;
    const text = page.getByLabel(label);
    const cancel = formWith(page, label).getByRole("button", { name: "Cancel" });
    await open();
    await expect(text).toBeFocused();
    await expect(
      formWith(page, label).getByRole("button", { name: "Comment" }),
    ).toBeVisible();
    await cancel.click();
    await expect(cancel).toHaveCount(0);
    expect(questions).toEqual([]);

    await open();
    await text.fill("Half a thought");
    await cancel.click();
    expect(questions).toHaveLength(1);
    await expect(text).toHaveValue("Half a thought");
    answer = true;
    await cancel.click();
    await expect(cancel).toHaveCount(0);
    await open();
    await expect(text).toHaveValue("");
    await cancel.click();
  }
  await expectBox(page.locator(".comment-box"), { height: 42 });
});

for (const size of [
  { width: 390, height: 800 },
  { width: 1437, height: 887 },
]) {
  test(`a link to the comments shows them, ${size.width} px wide`, async ({ page }) => {
    await page.setViewportSize(size);
    await signUp(page);
    const title = `Jump ${uniqueName()}`;
    const id = await createPostThroughApi(page.request, title, "Long text. ".repeat(300));
    for (let n = 1; n <= 20; n++) await writeThroughApi(page.request, id, `Number ${n}`);
    const link = page
      .getByRole("article")
      .filter({ hasText: title })
      .getByRole("link", { name: "20 comments" });
    /** How far the comments are from the bar at the top, which is 56 px high. */
    const gap = async () => (await box(page.locator("#comments"))).y - 56;
    const jumped = async () => Math.abs(await gap()) <= 1;

    await page.goto("/?sort=new");
    const comments = await holdFirstAnswer(page, "**/comments?*");
    await link.click();
    await comments.arrived();
    await comments.release();
    await expect(own(page, "Number 20")).toBeAttached();
    await expect.poll(jumped).toBe(true);

    // Back and Forward return to where you were
    await page.mouse.wheel(0, 300);
    await expect.poll(gap).toBeLessThan(-200);
    await page.goBack();
    await expect(link).toBeVisible();
    await page.goForward();
    await expect(own(page, "Number 20")).toBeAttached();
    await page.waitForTimeout(300); // time to jump, if it wrongly did
    expect(await jumped()).toBe(false);
    await page.goBack();

    // Someone who scrolls while the comments load isn't pulled back
    await page.unroute("**/comments?*");
    const slow = await holdFirstAnswer(page, "**/comments?*");
    await link.click();
    await slow.arrived();
    await expect(page.locator(".comment-placeholder").first()).toBeAttached();
    const scrolled = () => page.evaluate(() => window.scrollY);
    const landed = await scrolled();
    await page.mouse.move(size.width / 2, 400); // over the page, not the menu
    await page.mouse.wheel(0, -250);
    await expect.poll(scrolled).toBe(landed - 250);
    await slow.release();
    await expect(own(page, "Number 20")).toBeAttached();
    expect(await scrolled()).toBe(landed - 250);
  });
}

test("each problem with an account is beside its field, in plain words", async ({
  page,
}) => {
  const username = page.getByLabel("Username");
  const secret = page.getByLabel("Password");
  const signUpButton = page.getByRole("button", { name: "Sign up" });
  await page.goto("/signup");
  await fillAccountForm(page, "not ok!", "short");
  await signUpButton.click();
  await expect(username).toHaveAccessibleDescription(
    "Use 3 to 20 letters, digits, _ or -",
  );
  await expect(secret).toHaveAccessibleDescription("Use 12 to 128 characters");
  await expect(page.getByRole("alert")).toHaveCount(2);
  await fillAccountForm(page, "seed_user");
  await signUpButton.click();
  await expect(username).toHaveAccessibleDescription("That username is taken.");
  await expect(page.getByRole("alert")).toHaveCount(1);

  await page.goto("/login");
  await fillAccountForm(page, uniqueName());
  await page.getByRole("button", { name: "Log in" }).click();
  await expect(secret).toHaveAccessibleDescription("Wrong username or password.");
  await expect(secret).toHaveAttribute("aria-invalid", "true");
});

test("creating a post counts the title, and sends it once", async ({ page }) => {
  await signUp(page);
  await page.goto("/submit");
  const title = page.getByLabel("Title");
  await expect(page.locator(".title-length")).toHaveText("0/300");
  await title.fill("x".repeat(299));
  await title.press("End");
  await title.pressSequentially("yz");
  await expect(title).toHaveValue(`${"x".repeat(299)}y`);
  await expect(page.locator(".title-length")).toHaveText("300/300");

  let sent = 0;
  page.on("request", (request) => {
    if (request.method() === "POST" && request.url().endsWith("/api/posts")) sent++;
  });
  await page.getByLabel("Community").selectOption("baking");
  const answer = await holdFirstAnswer(page, "**/api/posts");
  const post = page.getByRole("button", { name: "Post", exact: true });
  await post.dblclick();
  await expect(post).toBeDisabled();
  await title.press("Enter");
  await answer.arrived();
  await answer.release();
  await expect(titles(page)).toBeVisible();
  expect(sent).toBe(1);
});

test("a post with a blank title says so beside the title", async ({ page }) => {
  await signUp(page);
  await page.goto("/submit");
  await page.getByLabel("Community").selectOption("baking");
  await page.getByLabel("Title").fill("   ");
  await page.getByRole("button", { name: "Post", exact: true }).click();
  await expect(page.getByLabel("Title")).toHaveAccessibleDescription("Must not be blank");
});

test("a thread and its forms work with the keyboard", async ({ page }) => {
  await openThread(page);
  const names = await tabUntil(
    page,
    own(page, "Child").getByRole("button", { name: "Reply" }),
  );
  expect(names.slice(names.indexOf("Back"))).toEqual([
    "Back",
    "Upvote",
    "Downvote",
    "5 comments",
    "Share",
    "Add a comment",
    "Cancel",
    "Comment",
    "Sort by: Best",
    expect.stringMatching(/^Comment by/),
    "Upvote",
    "Downvote",
    "Reply",
    "Delete",
    expect.stringMatching(/^Comment by/),
    "Upvote",
    "Downvote",
    "Reply",
  ]);
  await page.getByRole("button", { name: "Sort by: Best" }).press("Enter");
  await page.keyboard.press("Tab");
  await page.keyboard.press("Tab");
  await page.keyboard.press("Enter");
  await expect(page).toHaveURL(/sort=top/);
  await expect(page.getByRole("button", { name: "Sort by: Top" })).toBeVisible();
  await expect(page.getByLabel("Sort comments")).toBeHidden();

  await page.goto("/submit");
  await tabUntil(page, page.getByRole("button", { name: "Post", exact: true }));
});

for (const colorScheme of ["dark", "light"] as const) {
  test(`the other screens are easy to read in ${colorScheme} mode`, async ({ page }) => {
    await page.emulateMedia({ colorScheme });
    await page.goto("/signup");
    await fillAccountForm(page, "a", "b");
    await page.getByRole("button", { name: "Sign up" }).click();
    await expect(page.getByRole("alert")).toHaveCount(2);
    expect(await faintTexts(page)).toEqual([]);

    await openThread(page);
    const up = own(page, "Parent").getByRole("button", { name: "Upvote" });
    await up.click();
    await expect(up).toHaveAttribute("aria-pressed", "true");
    await own(page, "Child").getByRole("button", { name: "Downvote" }).click();
    await own(page, "Child").getByRole("button", { name: "Reply" }).click();
    expect(await faintTexts(page)).toEqual([]);
    await page.getByRole("button", { name: "Sort by: Best" }).click();
    expect(await faintTexts(page)).toEqual([]);
    // A placeholder isn't an element, so show its colour in one that is
    await page.getByLabel("Add a comment").evaluate((input) => {
      const text = document.createElement("p");
      text.textContent = "Join the conversation";
      text.style.color = getComputedStyle(input, "::placeholder").color;
      document.body.append(text);
    });
    expect(await faintTexts(page)).toEqual([]);

    for (const address of ["/submit", "/search?q=seed", "/search?q=qqqzzz", "/nothing"]) {
      await page.goto(address);
      await expect(page.getByRole("heading").first()).toBeVisible();
      expect(await faintTexts(page), address).toEqual([]);
    }
  });
}

test("no screen scrolls sideways at any width", async ({ page }) => {
  const { id } = await openThread(page);
  for (const address of [`/posts/${id}`, "/submit", "/search?q=seed", "/nothing"]) {
    await page.goto(address);
    await expect(page.getByRole("heading").first()).toBeVisible();
    for (const width of [320, 390, 575, 768, 959, 1024, 1200, 1440, 1876]) {
      await page.setViewportSize({ width, height: 800 });
      await expectNoSidewaysScroll(page);
    }
  }
});

test("while comments load, their places are grey", async ({ page }) => {
  const { id } = await openThread(page);
  await page.route("**/comments?*", () => {}); // never answers
  await page.goto(`/posts/${id}`);
  await expect(page.locator(".comment-placeholder")).toHaveCount(3);
  await expect(page.locator(".comments-end")).toContainText("Loading comments…");
});
