import { Link } from "react-router";
import type { Post } from "../api";
import { commentCount } from "../commentCounts";
import { timeAgo } from "../timeAgo";
import { VoteButtons } from "./VoteButtons";

export const countComments = (count: number) =>
  `${count} ${count === 1 ? "comment" : "comments"}`;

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
      <div className="post-actions">
        <VoteButtons kind="post" item={post} />
        {!full && (
          <Link to={`/posts/${post.id}#comments`} className="small">
            {countComments(commentCount(post))}
          </Link>
        )}
      </div>
    </article>
  );
}
