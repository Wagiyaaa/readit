import { useNavigate } from "react-router";
import type { Direction } from "../api";
import { useLoginPath } from "../useLoginPath";
import { useUser } from "../user";
import { castVote, useVote, type VoteTarget } from "../votes";

export function VoteButtons(target: VoteTarget) {
  const { user, setUser } = useUser();
  const { score, mine, error } = useVote(target);
  const navigate = useNavigate();
  const loginPath = useLoginPath();

  const logIn = () => navigate(loginPath);

  async function choose(direction: Direction) {
    if (user === null) return logIn();
    // Choosing the same arrow again takes the vote back
    const error = await castVote(target, direction === mine ? "none" : direction);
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
