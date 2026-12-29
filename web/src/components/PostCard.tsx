import { Link, useLocation } from "react-router";
import type { Post } from "../api";
import { commentCount } from "../commentCounts";
import { shortNumber } from "../shortNumber";
import { BackButton } from "./BackButton";
import { CommentIcon } from "./icons";
import { Picture } from "./Picture";
import { ShareButton } from "./ShareButton";
import { TimeAgo } from "./TimeAgo";
import { VoteButtons } from "./VoteButtons";

export const countComments = (count: number) =>
  `${count} ${count === 1 ? "comment" : "comments"}`;

function PostMeta({ post, full }: { post: Post; full: boolean }) {
  return (
    <div className="post-meta">
      {full && <BackButton />}
      <Picture name={post.community} />
      <div>
        <strong>
          {post.community ? `r/${post.community}` : "Community unavailable"}
        </strong>
        <span className="dot">•</span>
        <TimeAgo date={post["created-at"]} short={full} />
        {full && (
          <div className="post-author">
            {post.author ? `u/${post.author}` : "Author unavailable"}
          </div>
        )}
      </div>
    </div>
  );
}

function CommentsLink({ post, full }: { post: Post; full: boolean }) {
  const count = commentCount(post);
  // On the post's own page, the order of the comments must stay in the address
  const { search } = useLocation();
  const here = { search, hash: "#comments" };
  return (
    <Link to={full ? here : `/posts/${post.id}#comments`} className="pill">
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
        <CommentsLink post={post} full={full} />
        <ShareButton path={`/posts/${post.id}`} />
      </div>
    </article>
  );
}
