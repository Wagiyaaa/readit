import { Link, useLocation, useSearchParams } from "react-router";
import { ErrorMessage } from "../components/ErrorMessage";
import { PostCard } from "../components/PostCard";
import { PostPlaceholder } from "../components/PostPlaceholder";
import { useSearch } from "../useSearch";

const address = (q: string, page: number) =>
  `/search?${new URLSearchParams(page > 1 ? { q, page: String(page) } : { q })}`;

function Results({ q, page }: { q: string; page: number }) {
  const { results, error, load } = useSearch(q, page);
  const next = results?.["next-page"];
  return (
    <>
      <h1 className="search-title">Results for “{q}”</h1>
      <ul className="posts">
        {results?.posts.map((post) => (
          <li key={post.id}>
            <PostCard post={post} />
          </li>
        ))}
      </ul>
      {!results && !error && (
        <>
          <PostPlaceholder />
          <PostPlaceholder />
          <PostPlaceholder />
        </>
      )}
      <div className="feed-end" aria-live="polite">
        {!results && !error && <span className="visually-hidden">Searching…</span>}
        {error && (
          <>
            <ErrorMessage error={error} />
            <button type="button" className="btn btn-primary" onClick={load}>
              Try again
            </button>
          </>
        )}
        {results?.posts.length === 0 &&
          (page > 1 ? "No more results." : "No posts match your search.")}
      </div>
      {(page > 1 || next) && (
        <nav className="result-pages" aria-label="Pages of results">
          {page > 1 && (
            <Link to={address(q, page - 1)} className="pill">
              Previous page
            </Link>
          )}
          {next && (
            <Link to={address(q, next)} className="pill">
              Next page
            </Link>
          )}
        </nav>
      )}
    </>
  );
}

export function SearchPage() {
  const [params] = useSearchParams();
  const { key } = useLocation();
  const q = params.get("q")?.trim() ?? "";
  const page = Number(params.get("page") ?? 1);
  return (
    <>
      <title>{q ? `${q} · Search · Readit` : "Search · Readit"}</title>
      {q ? (
        <Results key={key} q={q} page={page} />
      ) : (
        <p className="feed-end">Type some words in the box to search.</p>
      )}
    </>
  );
}
