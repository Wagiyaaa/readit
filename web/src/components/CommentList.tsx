import type { Comment } from "../api";
import { type Parent, positionOf, repliesTo } from "../thread";
import type { useThread } from "../useThread";
import { CommentItem } from "./CommentItem";
import { MoreReplies } from "./MoreReplies";

/** What every part of a thread needs. */
export type Shared = {
  postId: number;
  replies: ReturnType<typeof useThread>;
  onWritten: (comment: Comment) => void;
};

type Props = Shared & { parent: Parent; level: number };

/** Deeper replies aren't moved further right, so there is room left for the text. */
const deepestIndent = 10;
const deepestIndentOnPhone = 5;

function indentOf(level: number) {
  if (level === 1) return "top-level";
  if (level > deepestIndent) return "no-indent";
  return level > deepestIndentOnPhone ? "no-indent-on-phone" : "";
}

/** The replies to one comment, or the top level, with everything below them. */
export function CommentList({ parent, level, ...shared }: Props) {
  const { thread, loadReplies } = shared.replies;
  const { hidden } = positionOf(thread, parent);
  const comments = repliesTo(thread, parent)
    .map((id) => thread.comments.get(id))
    .filter((comment) => comment !== undefined);
  if (comments.length === 0 && hidden === 0) return null;
  return (
    <ul className={`comment-list ${indentOf(level)}`}>
      {comments.map((comment) => (
        <CommentItem key={comment.id} comment={comment} level={level} {...shared} />
      ))}
      <MoreReplies
        hidden={hidden}
        kind={parent === null ? "comment" : "reply"}
        load={() => loadReplies(parent)}
      />
    </ul>
  );
}
