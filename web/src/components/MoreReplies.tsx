import { useState } from "react";
import type { ApiError } from "../api";
import { ErrorMessage } from "./ErrorMessage";

type Props = { hidden: number; load: () => Promise<ApiError | undefined> };

export function MoreReplies({ hidden, load }: Props) {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<ApiError>();

  async function loadMore() {
    setLoading(true);
    setError(await load());
    setLoading(false);
  }

  if (hidden === 0) return null;
  return (
    <div className="mt-2">
      <ErrorMessage error={error} />
      <button
        type="button"
        className="btn btn-sm btn-link px-0"
        disabled={loading}
        onClick={loadMore}
      >
        More replies ({hidden})
      </button>
    </div>
  );
}
