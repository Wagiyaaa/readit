import { useCallback, useEffect, useState } from "react";
import { useParams } from "react-router";
import { type ApiError, api, type Post, send } from "../api";
import { noteCommentCount } from "../commentCounts";
import { Comments } from "../components/Comments";
import { ErrorMessage } from "../components/ErrorMessage";
import { PostCard } from "../components/PostCard";
import { PostPlaceholder } from "../components/PostPlaceholder";
import { currentReader } from "../reader";
import { postsLoaded, startLoading } from "../votes";
import { NotFoundPage } from "./NotFoundPage";

function PostById({ id }: { id: number }) {
  const [post, setPost] = useState<Post>();
  const [error, setError] = useState<ApiError>();

  const load = useCallback(() => {
    setError(undefined);
    const startedAt = startLoading();
    const reader = currentReader();
    send(api.GET("/api/posts/{id}", { params: { path: { id } } })).then((answer) => {
      if (reader !== currentReader()) return;
      if (answer.data) postsLoaded([answer.data], startedAt);
      setPost(answer.data);
      setError(answer.error);
    });
  }, [id]);

  useEffect(load, [load]);

  // So the feed shows the new number after going back
  useEffect(() => {
    if (post) noteCommentCount(post);
  }, [post]);

  const countOneMore = () =>
    setPost((post) => post && { ...post, "comment-count": post["comment-count"] + 1 });

  if (error?.code === "not-found") return <NotFoundPage />;
  if (error) {
    return (
      <div className="feed-end">
        <ErrorMessage error={error} />
        <button type="button" className="btn btn-primary" onClick={load}>
          Try again
        </button>
      </div>
    );
  }
  if (!post) {
    return (
      <>
        <PostPlaceholder />
        <p className="visually-hidden">Loading post…</p>
      </>
    );
  }
  return (
    <>
      <title>{`${post.title} · Readit`}</title>
      <PostCard post={post} full />
      <Comments post={post} onWritten={countOneMore} />
    </>
  );
}

export function PostPage() {
  const { id = "" } = useParams();
  return /^\d+$/.test(id) ? <PostById key={id} id={Number(id)} /> : <NotFoundPage />;
}
