import { Link } from "react-router";
import type { Post } from "../api";
import { timeAgo } from "../timeAgo";

export function PostCard({ post, full = false }: { post: Post; full?: boolean }) {
  return (
    <article className="post">
      <div className="post-meta">
        <strong>{post.community ?? "Community unavailable"}</strong>
        {" · "}
        {post.author ? `Posted by ${post.author}` : "Author unavailable"}{" "}
        <time
          dateTime={post["created-at"]}
          title={new Date(post["created-at"]).toLocaleString()}
        >
          {timeAgo(post["created-at"])}
        </time>
      </div>
      {full ? (
        <h1>{post.title}</h1>
      ) : (
        <h2>
          <Link to={`/posts/${post.id}`}>{post.title}</Link>
        </h2>
      )}
      {post.body && (
        <p className={full ? "post-body" : "post-body post-preview"}>{post.body}</p>
      )}
      <div className="score">
        {post.score} {Math.abs(post.score) === 1 ? "point" : "points"}
      </div>
    </article>
  );
}
