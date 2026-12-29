import { useEffect, useRef } from "react";
import { Link, useLocation, useNavigationType, useSearchParams } from "react-router";
import type { Comment, CommentSort, Post } from "../api";
import { useLoginPath } from "../useLoginPath";
import { useUser } from "../user";
import { useThread } from "../useThread";
import { CommentForm } from "./CommentForm";
import { CommentList } from "./CommentList";
import { ErrorMessage } from "./ErrorMessage";
import { countComments } from "./PostCard";

const sorts: [CommentSort, string][] = [
  ["best", "Best"],
  ["top", "Top"],
  ["new", "New"],
];

type Props = { post: Post; onWritten: () => void };

export function Comments({ post, onWritten }: Props) {
  const { user } = useUser();
  const [params] = useSearchParams();
  const loginPath = useLoginPath();
  const sort = sorts.find(([name]) => name === params.get("sort"))?.[0] ?? "best";
  const replies = useThread(post.id, sort);
  const { thread, error, loadFirst, addComment } = replies;
  const loaded = thread.positions.has(null);

  // A link to #comments should show them, but Back returns to where you were
  const section = useRef<HTMLElement>(null);
  const { hash } = useLocation();
  const cameBack = useNavigationType() === "POP";
  const jump = hash === "#comments" && !cameBack;
  useEffect(() => {
    if (jump) section.current?.scrollIntoView();
  }, [jump]);

  function showWritten(comment: Comment) {
    addComment(comment);
    onWritten();
  }

  return (
    <section ref={section} id="comments" className="comments">
      <h2>{countComments(post["comment-count"])}</h2>
      {user === null && (
        <Link to={loginPath} className="comment-box">
          Log in to comment
        </Link>
      )}
      {user && (
        <CommentForm
          postId={post.id}
          parent={null}
          label="Add a comment"
          button="Comment"
          onWritten={showWritten}
        />
      )}
      <nav className="tabs" aria-label="Sort comments">
        {sorts.map(([name, label]) => (
          <Link
            key={name}
            to={`/posts/${post.id}${name === "best" ? "" : `?sort=${name}`}`}
            aria-current={sort === name ? "page" : undefined}
            preventScrollReset
          >
            {label}
          </Link>
        ))}
      </nav>
      <CommentList
        postId={post.id}
        replies={replies}
        onWritten={showWritten}
        parent={null}
        level={1}
      />
      <div aria-live="polite">
        {!loaded && !error && "Loading comments…"}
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
