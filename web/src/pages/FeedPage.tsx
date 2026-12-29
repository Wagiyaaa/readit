import { useEffect, useRef } from "react";
import { Link, useSearchParams } from "react-router";
import type { Sort } from "../api";
import { ErrorMessage } from "../components/ErrorMessage";
import { PostCard } from "../components/PostCard";
import { PostPlaceholder } from "../components/PostPlaceholder";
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
      <div ref={end} />
      {/* Where the next posts will be, so the page stays still when they arrive */}
      {!done && !error && (
        <>
          <PostPlaceholder />
          <PostPlaceholder />
          <PostPlaceholder />
        </>
      )}
      <div className="feed-end" aria-live="polite">
        {loading && <span className="visually-hidden">Loading posts…</span>}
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
      <nav className="tabs" aria-label="Sort posts">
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
