import { useEffect, useRef } from "react";
import { Link, useSearchParams } from "react-router";
import type { Sort } from "../api";
import { ErrorMessage } from "../components/ErrorMessage";
import { PostCard } from "../components/PostCard";
import { useFeed } from "../useFeed";

function PostList({ sort }: { sort: Sort }) {
  const { posts, done, error, loading, loadMore } = useFeed(sort);
  const end = useRef<HTMLDivElement>(null);

  // Load the next page shortly before the reader reaches the end
  useEffect(() => {
    if (!end.current || done || loading || error) return;
    const observer = new IntersectionObserver(
      ([entry]) => entry?.isIntersecting && loadMore(),
      { rootMargin: "600px" },
    );
    observer.observe(end.current);
    return () => observer.disconnect();
  }, [done, loading, error, loadMore]);

  return (
    <>
      <ul className="posts">
        {posts.map((post) => (
          <li key={post.id}>
            <PostCard post={post} />
          </li>
        ))}
      </ul>
      <div ref={end} className="feed-end" aria-live="polite">
        {loading && "Loading posts…"}
        {error && (
          <>
            <ErrorMessage error={error} />
            <button type="button" className="btn btn-primary" onClick={loadMore}>
              Try again
            </button>
          </>
        )}
        {done && (posts.length ? "You've reached the end." : "No posts yet.")}
      </div>
    </>
  );
}

export function FeedPage() {
  const [params] = useSearchParams();
  const sort: Sort = params.get("sort") === "new" ? "new" : "hot";
  return (
    <>
      <title>Readit</title>
      <h1 className="visually-hidden">Posts</h1>
      <nav className="sorts" aria-label="Sort posts">
        <Link to="/" aria-current={sort === "hot" ? "page" : undefined}>
          Hot
        </Link>
        <Link to="/?sort=new" aria-current={sort === "new" ? "page" : undefined}>
          New
        </Link>
      </nav>
      <PostList key={sort} sort={sort} />
    </>
  );
}
