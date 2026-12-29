import { Link } from "react-router";

export function NotFoundPage() {
  return (
    <div className="not-found">
      <title>Not found · Readit</title>
      <h1>There's nothing here</h1>
      <p>The link may be wrong, or the post may be gone.</p>
      <Link to="/" className="btn btn-primary">
        Go to the feed
      </Link>
    </div>
  );
}
