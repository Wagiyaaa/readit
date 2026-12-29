---
name: Readit
description: Reddit's look, measured from its website in December 2026
colors:
  page: "#0e1113"
  panel: "#000000"
  control: "#2a3236"
  outline: "#3e4142"
  divider: "#26282a"
  text-strong: "#eef1f3"
  text-menu: "#dbe4e9"
  text: "#b7cad4"
  text-quiet: "#8ba2ad"
  heading-quiet: "#748791"
  placeholder: "#878a8c"
  thread-line: "#303030"
  action: "#d93900"
  link: "#648efc"
typography:
  title:
    fontFamily: "system-ui, 'Segoe UI', Roboto, sans-serif"
    fontSize: "18px"
    fontWeight: 600
    lineHeight: "24px"
  body:
    fontSize: "14px"
    fontWeight: 400
    lineHeight: "20px"
  label:
    fontSize: "12px"
    fontWeight: 600
    lineHeight: "16px"
rounded:
  panel: "16px"
  item: "8px"
  pill: "999px"
components:
  post-pill:
    backgroundColor: "{colors.control}"
    textColor: "{colors.text-strong}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
    height: "32px"
  search-box:
    backgroundColor: "{colors.control}"
    rounded: "{rounded.pill}"
    height: "42px"
    width: "560px"
---

# Design System: Readit

## Overview
Flat and dark, with thin lines instead of cards. Posts are the only thing with weight.
Measured from Reddit at about 1876 px wide, in dark mode. **Not measured yet:** light mode,
the phone view, search results and all forms. What we have for those is our best guess until we can compare.

## Colors
Use the names above, never a raw colour in a component. They are in
`web/src/styles/_colors.scss`, with light mode and the colours for hovering, errors and
pictures, which weren't measured. Orange (`action`) is for Log in,
Post and an upvote. `link` is for links inside text only.

- An upvoted pill is filled with `action`. A downvoted one is filled with `#6a5cff`. Both
  have white text. (From memory of Reddit, not measured.)
- Under a comment, a vote colours only the arrow and the number: `#ff6a33` or `#9a90ff`.
  These are lighter than Reddit's, so that they can be read. (Not measured.)

## Typography
The computer's own font. On Windows that is Segoe UI, which is what the measured pages
show. Don't download a font.

## Layout
- **Header:** 56 px and a 1 px `outline` line below. Logo 22 px from the left, search box
  centred in the window, buttons on the right.
- **Left menu, logged in:** 270 px wide, same colour as the page, with a 1 px `outline`
  line on its right. A round 32 px button on that line folds the menu. Items are 40 px
  high and 231 px wide, 15 px from the left. The current one has a `control` background
  and `item` corners.
- **Left panel, logged out:** 283 px wide, 14 px from the left, `panel` colour, asking
  people to sign up.
- **Feed:** 732 px wide, with content 16 px inside it. Right column 316 px, 24 px away.
- **Post:** one line with a 24 px round picture, community and time, then title, text (at
  most 3 lines) and pills 12 px apart. A 1 px `divider` between posts, no box.
- **A post's own page:** the same column. A round 32 px back button, then a 32 px picture,
  community, time and author. The title is 24 px on 30 px lines. Then the text and pills.
  From 1480 px the back button stands left of the column.
- **Comments:** no boxes. The comment box is 42 px high, fully round, with a 1 px `outline`
  and 16 px `placeholder` text. "Sort by" is a 40 px row, 12 px below it.
  - Pictures are 32 px. Text starts 40 px from the picture's left edge. A comment with one
    line of text and its replies are 96 px apart.
  - Each level goes 32 px to the right, down to level 10. Deeper replies stay below their
    comment. Below 576 px wide, pictures are 24 px, a level is 20 px, and this stops at
    level 5. That leaves over 170 px for text on a 320 px phone.
  - Names are bold `text-strong`, times `text-quiet`, and the buttons plain `text-quiet`.
  - Lines are 1 px `thread-line`, from the middle of a picture down, with a curve into each
    reply. The fold button (a `text-strong` circled minus) sits on the line, level with the
    buttons. A folded comment is one line with a circled plus.
  - "More replies" is 12 px `heading-quiet` text after a circled plus on the line.
- **Forms:** filled `control` fields with 20 px corners. The field's name is inside it, and
  moves up when there is text. Help, problems and the title's length are 12 px, below.
- **Tabs above the feed:** the selected one is `text-strong` with a 2 px line under it, the
  others `text-quiet`.

## Elevation & Depth
None. No shadows, gradients or glass, except a small shadow on something that floats over
the page.

## Shapes
Controls are fully round. The panel on the left is 16 px and the one on the right 8 px. Posts
have no shape, except a rounded, slightly lighter background under the mouse. (That
background is from memory of Reddit, not measured.)

## Do's and Don'ts
- Do shorten numbers as Reddit does: `1.2K`. Do write times as `5 hr. ago` in lists of
  posts, and as `5h ago` on a post's own page.
- Don't put a box, border or shadow around a post.
- Don't add links or buttons for things that aren't built.
