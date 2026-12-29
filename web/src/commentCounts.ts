import type { Post } from "./api";

// The feed keeps its posts for Back, so their numbers of comments may be old.
// Deleted comments still count, so a number never goes down: the highest is newest.
const highest = new Map<number, number>();

export const commentCount = (post: Post) =>
  Math.max(post["comment-count"], highest.get(post.id) ?? 0);

export function noteCommentCount(post: Post) {
  highest.set(post.id, commentCount(post));
}
