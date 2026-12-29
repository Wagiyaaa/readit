# Definition of done

An agent never decides that its own work is done. The evidence does.

## Two levels of checking
The lead picks the level before any code, and writes it in the checklist. If unsure,
it is full.

| | Full | Light |
|---|---|---|
| For | Logins, permissions, votes, one person seeing another's data, and anything that could lose data | Pages and styling |
| Checklist | As many items as it needs | About 10 items |
| Each test seen failing | Yes | Not needed |
| Independent review | Until no serious bugs are left | One, of up to 20 minutes, without breaking the code on purpose |

Anything in neither list is full, unless the owner agrees to light. A feature can have
parts at both levels. Whatever a light review didn't reach goes under "Known limits".
`bin/check`, CI and an independent review are needed for every merge.

## Serious bugs
Only these stop a merge:
- lost or damaged data
- a security hole, or one person's votes or data shown to someone else
- a main feature that doesn't work

The reviewer decides whether a bug is serious, not the builder. If unsure, it is.

Any other bug becomes a GitHub issue, and is listed in the PR under "Known limits".

## Before any code
The lead writes a checklist in `docs/checklists/<feature>.md`. Each item is
something you can observe, with exact numbers where they matter:

- Good: "20 identical upvotes sent at once change the score by exactly 1."
- Bad: "Voting handles duplicates."

Builders may ask for an item to be changed. They may not drop or reword one
themselves.

## Done means all of these
1. **Every item has a test,** named in the checklist. At the full level, the test was
   seen failing before the change, or when the code it protects was deliberately broken.
   At the light level this isn't needed, but the PR says which tests were not seen
   failing. The owner can approve an exception, which is written in the checklist.
2. **`bin/check` prints `ALL CHECKS PASSED`** on the final commit, with nothing
   uncommitted, and CI passes on that same commit.
3. **An independent reviewer found no serious bugs in that commit.** They get the
   checklist and the code, not the builder's opinion of it. They must try to make
   it fail, and report what they ran and what happened. If the code changes after a
   review, a reviewer checks those changes before the merge. At the light level this
   can be a short look at only the changes. Use the `reviewer` agent in
   `.claude/agents/reviewer.md`.
4. **Known bugs, and everything untested or uncertain, are listed** in the PR under
   "Known limits".

If any of these is missing, the work is **not done**. "Should work", "probably"
and "looks good" are not evidence.

## Reporting
A report uses one of three words, followed by the evidence:

- **DONE,** with all of these. If one is missing, the word is NOT DONE:
  - the commit
  - the last lines of `bin/check` on it, and the link to its CI run
  - for each checklist item, its test, and how it was seen failing or, at the light
    level or under an exception the owner approved, that it wasn't
  - the reviewer's verdict, the commit they reviewed, and what changed since
  - what is untested or uncertain, or "nothing known"
- **NOT DONE:** what is missing or failing, with the output.
- **BLOCKED:** the question that needs an answer, and from whom.

A builder's own report is therefore always NOT DONE until the review: "NOT DONE:
ready for review", with the rest of the evidence.

An agent that isn't sure reports NOT DONE. That is a good report. A wrong DONE is
the worst one.

## Not allowed
- Skipping, deleting or loosening a test to make it pass
- Retrying a flaky test until it passes: find out why it is flaky
- Changing the API contract or a decision record without asking the lead

## Merging
The lead merges when all four points hold. The owner decides on designs, anything
that can't be undone, anything that costs money, and how Readit looks.
