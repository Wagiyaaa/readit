import { useState } from "react";
import { useNavigate } from "react-router";
import { type ApiError, api, type Comment, send } from "../api";
import { useLoginPath } from "../useLoginPath";
import { useUser } from "../user";
import { CommentForm } from "./CommentForm";
import type { Shared } from "./CommentList";
import { ErrorMessage } from "./ErrorMessage";
import { CommentIcon } from "./icons";
import { VoteButtons } from "./VoteButtons";

type Props = Shared & { comment: Comment };

/** The buttons under a comment, and the box for a reply. */
export function CommentActions({ comment, postId, replies, onWritten }: Props) {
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
          <CommentIcon />
          Reply
        </button>
        {mine && (
          <button type="button" className="text-button" onClick={remove}>
            Delete
          </button>
        )}
      </div>
      <div className="comment-extra">
        <ErrorMessage error={error} />
        {replying && (
          <CommentForm
            postId={postId}
            parent={comment.id}
            label="Your reply"
            placeholder="Your reply"
            startOpen
            onWritten={showWritten}
            onCancel={() => setReplying(false)}
          />
        )}
      </div>
    </>
  );
}
