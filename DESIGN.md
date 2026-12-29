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
Measured from Reddit at about 1876 px wide, in dark mode. **Not measured yet:** light mode
and the phone view. What we have for those is our best guess until we can compare.

## Colors
Use the names above, never a raw colour in a component. They are in
`web/src/styles/_colors.scss`, with light mode and the colours for hovering, errors and
pictures, which weren't measured. Orange (`action`) is for Log in,
Post and an upvote. `link` is for links inside text only.

- An upvoted pill is filled with `action`. A downvoted one is filled with `#6a5cff`. Both
  have white text. (From memory of Reddit, not measured.)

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
- Do shorten numbers as Reddit does: `1.2K`. Do write times as `5 hr. ago`.
- Don't put a box, border or shadow around a post.
- Don't add links or buttons for things that aren't built.
