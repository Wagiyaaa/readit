import { useLocation, useNavigate } from "react-router";
import type { Direction, Post } from "../api";
import { useUser } from "../user";
import { castVote, useVote } from "../votes";

export function VoteButtons({ post }: { post: Post }) {
  const { user, setUser } = useUser();
  const { score, mine, error } = useVote(post);
  const navigate = useNavigate();
  const { pathname, search } = useLocation();

  const logIn = () => navigate(`/login?next=${encodeURIComponent(pathname + search)}`);

  async function choose(direction: Direction) {
    if (user === null) return logIn();
    // Choosing the same arrow again takes the vote back
    const error = await castVote(post, direction === mine ? "none" : direction);
    if (error?.code === "not-logged-in") {
      setUser(null);
      logIn();
    }
  }

  const arrow = (direction: "up" | "down", name: string, symbol: string) => (
    <button
      type="button"
      className={`vote vote-${direction}`}
      aria-label={name}
      aria-pressed={mine === direction}
      onClick={() => choose(direction)}
    >
      {symbol}
    </button>
  );

  return (
    <div className="votes">
      {arrow("up", "Upvote", "▲")}
      <span className="score">
        {score} {Math.abs(score) === 1 ? "point" : "points"}
      </span>
      {arrow("down", "Downvote", "▼")}
      {error && (
        <span className="text-danger small" role="alert">
          Your vote wasn't saved. {error.message}
        </span>
      )}
    </div>
  );
}
