# Definition of done

An agent never decides that its own work is done. The evidence does.

## Before any code
The lead writes a checklist in `docs/checklists/<feature>.md`. Each item is
something you can observe, with exact numbers where they matter:

- Good: "20 identical upvotes sent at once change the score by exactly 1."
- Bad: "Voting handles duplicates."

Builders may ask for an item to be changed. They may not drop or reword one
themselves.

## Done means all of these
1. **Every item has a test,** named in the checklist. The test was seen failing
   before the change, or when the code it protects was deliberately broken.
2. **`bin/check` prints `ALL CHECKS PASSED`** on the final commit, with nothing
   uncommitted, and CI passes on that same commit.
3. **An independent reviewer found no open problems in that commit.** They get the
   checklist and the code, not the builder's opinion of it. They must try to break
   it, and report what they ran and what happened. If the code changes after a
   review, a reviewer checks the changes too.
4. **Everything untested or uncertain is listed** in the PR under "Known limits".

If any of these is missing, the work is **not done**. "Should work", "probably"
and "looks good" are not evidence.

## Reporting
A report uses one of three words, followed by the evidence:

- **DONE,** with all of these. If one is missing, the word is NOT DONE:
  - the commit
  - the last lines of `bin/check` on it, and the link to its CI run
  - for each checklist item, its test, and how that test was seen failing
  - the reviewer's verdict, and the commit they reviewed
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
