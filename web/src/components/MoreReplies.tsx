import { useState } from "react";
import type { ApiError } from "../api";
import { ErrorMessage } from "./ErrorMessage";
import { CirclePlusIcon } from "./icons";

type Props = {
  hidden: number;
  /** "comment" at the top level, "reply" below that */
  kind: "comment" | "reply";
  load: () => Promise<ApiError | undefined>;
};

const plurals = { comment: "comments", reply: "replies" };

export function MoreReplies({ hidden, kind, load }: Props) {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<ApiError>();

  async function loadMore() {
    setLoading(true);
    setError(await load());
    setLoading(false);
  }

  if (hidden === 0) return null;
  return (
    <li className="more-replies">
      <button type="button" disabled={loading} onClick={loadMore}>
        <CirclePlusIcon />
        {hidden} more {hidden === 1 ? kind : plurals[kind]}
      </button>
      <ErrorMessage error={error} />
    </li>
  );
}
