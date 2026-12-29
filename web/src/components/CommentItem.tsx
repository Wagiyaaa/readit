import { useState } from "react";
import type { Comment } from "../api";
import { countReplies } from "../thread";
import { CommentActions } from "./CommentActions";
import { CommentList, type Shared } from "./CommentList";
import { CircleMinusIcon, CirclePlusIcon } from "./icons";
import { Picture } from "./Picture";
import { TimeAgo } from "./TimeAgo";

type Props = Shared & { comment: Comment; level: number };

/** A comment, and everything below it. */
export function CommentItem({ comment, level, ...shared }: Props) {
  const [open, setOpen] = useState(true);
  const { thread } = shared.replies;
  const deleted = comment.deleted || thread.deleted.has(comment.id);
  const author = deleted ? "[deleted]" : (comment.author ?? "Author unavailable");
  const replies = countReplies(thread, comment.id);
  const look = ["comment-own", replies > 0 && "with-replies", !open && "folded"];
  return (
    <li className="comment">
      <div className={look.filter(Boolean).join(" ")}>
        {replies > 0 && (
          <button
            type="button"
            className="fold-comment"
            aria-label={`Comment by ${author}`}
            aria-expanded={open}
            onClick={() => setOpen(!open)}
          >
            {open ? <CircleMinusIcon /> : <CirclePlusIcon />}
          </button>
        )}
        <Picture name={deleted ? null : comment.author} />
        <div className="comment-meta">
          <strong>{author}</strong>
          <span className="dot">•</span>
          <TimeAgo date={comment["created-at"]} short />
          {!open && (
            <>
              <span className="dot">•</span>
              {replies} {replies === 1 ? "reply" : "replies"} hidden
            </>
          )}
        </div>
        {/* Hidden rather than removed, so a reply being written isn't lost */}
        <div className="comment-content" hidden={!open}>
          {deleted ? (
            <p className="comment-gone">This comment was deleted.</p>
          ) : (
            <>
              <p className="comment-body">{comment.body}</p>
              <CommentActions comment={comment} {...shared} />
            </>
          )}
        </div>
      </div>
      <div hidden={!open}>
        <CommentList parent={comment.id} level={level + 1} {...shared} />
      </div>
    </li>
  );
}
