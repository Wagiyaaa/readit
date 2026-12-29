import { useRef } from "react";
import { Link, useSearchParams } from "react-router";
import type { Comment, CommentSort, Post } from "../api";
import { useJumpToComments } from "../useJumpToComments";
import { useLoginPath } from "../useLoginPath";
import { useUser } from "../user";
import { useThread } from "../useThread";
import { CommentForm } from "./CommentForm";
import { CommentList } from "./CommentList";
import { CommentPlaceholder } from "./CommentPlaceholder";
import { ErrorMessage } from "./ErrorMessage";
import { countComments } from "./PostCard";
import { SortMenu, sorts } from "./SortMenu";

const sortNames = Object.keys(sorts) as CommentSort[];

type Props = { post: Post; onWritten: () => void };

export function Comments({ post, onWritten }: Props) {
  const { user } = useUser();
  const [params] = useSearchParams();
  const loginPath = useLoginPath();
  const sort = sortNames.find((name) => name === params.get("sort")) ?? "best";
  const replies = useThread(post.id, sort);
  const { thread, error, loadFirst, addComment } = replies;
  const loaded = thread.positions.has(null);

  const section = useRef<HTMLElement>(null);
  useJumpToComments(section, loaded);

  function showWritten(comment: Comment) {
    addComment(comment);
    onWritten();
  }

  return (
    <section ref={section} id="comments" className="comments">
      <h2 className="visually-hidden">{countComments(post["comment-count"])}</h2>
      {!user && (
        <Link to={loginPath} className="comment-box">
          Join the conversation
        </Link>
      )}
      {user && (
        <CommentForm
          postId={post.id}
          parent={null}
          label="Add a comment"
          placeholder="Join the conversation"
          onWritten={showWritten}
        />
      )}
      <SortMenu postId={post.id} sort={sort} />
      <CommentList
        postId={post.id}
        replies={replies}
        onWritten={showWritten}
        parent={null}
        level={1}
      />
      {!loaded && !error && (
        <>
          <CommentPlaceholder />
          <CommentPlaceholder />
          <CommentPlaceholder />
        </>
      )}
      <div className="comments-end" aria-live="polite">
        {!loaded && !error && <span className="visually-hidden">Loading comments…</span>}
        {error && (
          <>
            <ErrorMessage error={error} />
            <button type="button" className="btn btn-primary" onClick={loadFirst}>
              Try again
            </button>
          </>
        )}
        {loaded && thread.comments.size === 0 && "No comments yet."}
      </div>
    </section>
  );
}
