import { Link } from "react-router";

export function NotFoundPage() {
  return (
    <div className="panel text-center py-5">
      <title>Not found · Readit</title>
      <h1 className="h4">There's nothing here</h1>
      <p>The link may be wrong, or the post may be gone.</p>
      <Link to="/">Go to the feed</Link>
    </div>
  );
}
