import { Link } from "react-router";
import type { Post } from "../api";
import { commentCount } from "../commentCounts";
import { shortNumber } from "../shortNumber";
import { timeAgo } from "../timeAgo";
import { CommentIcon } from "./icons";
import { Picture } from "./Picture";
import { ShareButton } from "./ShareButton";
import { VoteButtons } from "./VoteButtons";

export const countComments = (count: number) =>
  `${count} ${count === 1 ? "comment" : "comments"}`;

function PostMeta({ post, full }: { post: Post; full: boolean }) {
  return (
    <div className="post-meta">
      <Picture name={post.community ?? "?"} />
      <div>
        <strong>
          {post.community ? `r/${post.community}` : "Community unavailable"}
        </strong>
        <span className="dot">•</span>
        <time
          dateTime={post["created-at"]}
          title={new Date(post["created-at"]).toLocaleString()}
        >
          {timeAgo(post["created-at"])}
        </time>
        {full && <div>{post.author ? `u/${post.author}` : "Author unavailable"}</div>}
      </div>
    </div>
  );
}

function CommentsLink({ post }: { post: Post }) {
  const count = commentCount(post);
  return (
    <Link to={`/posts/${post.id}#comments`} className="pill">
      <CommentIcon />
      {shortNumber(count)}
      <span className="visually-hidden">{count === 1 ? " comment" : " comments"}</span>
    </Link>
  );
}

export function PostCard({ post, full = false }: { post: Post; full?: boolean }) {
  return (
    <article className={full ? "post post-full" : "post"}>
      <PostMeta post={post} full={full} />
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
        {!full && <CommentsLink post={post} />}
        <ShareButton path={`/posts/${post.id}`} />
      </div>
    </article>
  );
}
