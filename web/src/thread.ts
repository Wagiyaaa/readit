import type { Comment, CommentPage } from "./api";

// The comments a page has, as plain data. See "More replies" in
// docs/checklists/comments.md.

/** The id of the comment being answered, or null at the top level. */
export type Parent = number | null;

/** How far we are in the server's list of direct replies, and what is left. */
type Position = { skip: number; hidden: number };

export type Thread = {
  comments: Map<number, Comment>;
  /** The ids of each comment's replies, in the order to show them */
  replies: Map<Parent, number[]>;
  /** Only for comments that came in a list from the server, and the top level */
  positions: Map<Parent, Position>;
  /** Deleted here. A list that was already on its way may not know that. */
  deleted: Set<number>;
};

export const emptyThread: Thread = {
  comments: new Map(),
  replies: new Map(),
  positions: new Map(),
  deleted: new Set(),
};

export const repliesTo = (thread: Thread, parent: Parent) =>
  thread.replies.get(parent) ?? [];

export const positionOf = (thread: Thread, parent: Parent): Position =>
  thread.positions.get(parent) ?? { skip: 0, hidden: 0 };

/** Every reply below a comment, at any depth, whether it has been loaded or not. */
export const countReplies = (thread: Thread, parent: number): number =>
  repliesTo(thread, parent).reduce(
    (sum, reply) => sum + 1 + countReplies(thread, reply),
    positionOf(thread, parent).hidden,
  );

export const countDirectReplies = (page: CommentPage, parent: Parent) =>
  page.comments.filter((comment) => comment["parent-id"] === parent).length;

/**
 * Adds the answer to "the replies to `parent`, after the first `skip`". Comments we
 * already have stay as they are, but still count in the position.
 */
export function addAnswer(
  thread: Thread,
  parent: Parent,
  skip: number,
  page: CommentPage,
): Thread {
  const comments = new Map(thread.comments);
  const replies = new Map(thread.replies);
  const positions = new Map(thread.positions);
  positions.set(parent, {
    skip: skip + countDirectReplies(page, parent),
    hidden: page.hidden,
  });
  for (const comment of page.comments) {
    const { id, "parent-id": above } = comment;
    if (!positions.has(id)) {
      const hidden = comment["hidden-replies"];
      positions.set(id, { skip: countDirectReplies(page, id), hidden });
    }
    if (!comments.has(id)) {
      comments.set(id, comment);
      replies.set(above, [...(replies.get(above) ?? []), id]);
    }
  }
  return { ...thread, comments, replies, positions };
}

/** Puts a comment written here first among its siblings, where its writer sees it. */
export function addWritten(thread: Thread, comment: Comment): Thread {
  if (thread.comments.has(comment.id)) return thread;
  const parent = comment["parent-id"];
  return {
    ...thread,
    comments: new Map(thread.comments).set(comment.id, comment),
    replies: new Map(thread.replies).set(parent, [
      comment.id,
      ...repliesTo(thread, parent),
    ]),
  };
}

export const markDeleted = (thread: Thread, id: number): Thread => ({
  ...thread,
  deleted: new Set(thread.deleted).add(id),
});
