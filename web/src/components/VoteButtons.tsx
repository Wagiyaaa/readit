import type { ReactNode } from "react";
import { useNavigate } from "react-router";
import type { Direction } from "../api";
import { shortNumber } from "../shortNumber";
import { useLoginPath } from "../useLoginPath";
import { useUser } from "../user";
import { castVote, useVote, type VoteTarget } from "../votes";
import { DownvoteIcon, UpvoteIcon } from "./icons";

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

  const arrow = (direction: "up" | "down", name: string, icon: ReactNode) => (
    <button
      type="button"
      className={`vote vote-${direction}`}
      aria-label={name}
      aria-pressed={mine === direction}
      onClick={() => choose(direction)}
    >
      {icon}
    </button>
  );

  return (
    <>
      <div className={`votes voted-${mine}`}>
        {arrow("up", "Upvote", <UpvoteIcon filled={mine === "up"} />)}
        <span className="score">
          {shortNumber(score)}
          <span className="visually-hidden">
            {Math.abs(score) === 1 ? " point" : " points"}
          </span>
        </span>
        {arrow("down", "Downvote", <DownvoteIcon filled={mine === "down"} />)}
      </div>
      {error && (
        <span className="problem" role="alert">
          Your vote wasn't saved. {error.message}
        </span>
      )}
    </>
  );
}
