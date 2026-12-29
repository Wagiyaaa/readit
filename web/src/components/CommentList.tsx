import { useId, useState } from "react";
import { useNavigate } from "react-router";
import { type ApiError, api, type Comment, send } from "../api";
import { type Parent, positionOf, repliesTo } from "../thread";
import { timeAgo } from "../timeAgo";
import { useLoginPath } from "../useLoginPath";
import { useUser } from "../user";
import type { useThread } from "../useThread";
import { CommentForm } from "./CommentForm";
import { ErrorMessage } from "./ErrorMessage";
import { MinusIcon, PlusIcon } from "./icons";
import { MoreReplies } from "./MoreReplies";
import { VoteButtons } from "./VoteButtons";

/** What every part of a thread needs. */
type Shared = {
  postId: number;
  replies: ReturnType<typeof useThread>;
  onWritten: (comment: Comment) => void;
};

/** Deeper replies aren't moved further right, so they fit on a phone. */
const deepestIndent = 10;

type ListProps = Shared & { parent: Parent; level: number };

/** The replies to one comment, or the top level, with everything below them. */
export function CommentList({ parent, level, ...shared }: ListProps) {
  const { thread, loadReplies } = shared.replies;
  const ids = repliesTo(thread, parent);
  const indented = level > 1 && level <= deepestIndent;
  return (
    <div className={indented ? "indented" : undefined}>
      {ids.length > 0 && (
        <ul className="comment-list">
          {ids.map((id) => {
            const comment = thread.comments.get(id);
            return (
              comment && (
                <CommentItem key={id} comment={comment} level={level} {...shared} />
              )
            );
          })}
        </ul>
      )}
      <MoreReplies
        hidden={positionOf(thread, parent).hidden}
        load={() => loadReplies(parent)}
      />
    </div>
  );
}

function CommentItem({
  comment,
  level,
  ...shared
}: Shared & { comment: Comment; level: number }) {
  const [open, setOpen] = useState(true);
  const contentId = useId();
  const deleted = comment.deleted || shared.replies.thread.deleted.has(comment.id);
  const author = deleted ? "[deleted]" : (comment.author ?? "Author unavailable");
  return (
    <li className="comment">
      <div className="comment-meta">
        <button
          type="button"
          className="comment-toggle"
          aria-label={`Comment by ${author}`}
          aria-expanded={open}
          aria-controls={contentId}
          onClick={() => setOpen(!open)}
        >
          {open ? <MinusIcon /> : <PlusIcon />}
        </button>
        <strong>{author}</strong>
        <span className="dot">•</span>
        <time
          dateTime={comment["created-at"]}
          title={new Date(comment["created-at"]).toLocaleString()}
        >
          {timeAgo(comment["created-at"])}
        </time>
      </div>
      {/* Hidden rather than removed, so a reply being written isn't lost */}
      <div id={contentId} hidden={!open}>
        {!deleted && (
          <>
            <p className="comment-body">{comment.body}</p>
            <CommentActions comment={comment} {...shared} />
          </>
        )}
        <CommentList parent={comment.id} level={level + 1} {...shared} />
      </div>
    </li>
  );
}

function CommentActions({
  comment,
  postId,
  replies,
  onWritten,
}: Shared & { comment: Comment }) {
  const { user } = useUser();
  const navigate = useNavigate();
  const loginPath = useLoginPath();
  const [replying, setReplying] = useState(false);
  const [error, setError] = useState<ApiError>();
  const mine = !!user && user.username === comment.author;

  async function remove() {
    if (!window.confirm("Delete this comment? Its text can't be brought back.")) return;
    const { error } = await send(
      api.DELETE("/api/comments/{id}", { params: { path: { id: comment.id } } }),
    );
    setError(error);
    if (!error) replies.markDeleted(comment.id);
  }

  function showWritten(written: Comment) {
    setReplying(false);
    onWritten(written);
  }

  return (
    <>
      <div className="comment-actions">
        <VoteButtons kind="comment" item={comment} />
        <button
          type="button"
          className="text-button"
          onClick={() => (user === null ? navigate(loginPath) : setReplying(true))}
        >
          Reply
        </button>
        {mine && (
          <button type="button" className="text-button" onClick={remove}>
            Delete
          </button>
        )}
      </div>
      <ErrorMessage error={error} />
      {replying && (
        <CommentForm
          postId={postId}
          parent={comment.id}
          label="Your reply"
          button="Post reply"
          autoFocus
          onWritten={showWritten}
          onCancel={() => setReplying(false)}
        />
      )}
    </>
  );
}
