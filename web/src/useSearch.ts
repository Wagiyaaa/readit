import { useCallback, useEffect, useState } from "react";
import { useNavigationType } from "react-router";
import { type ApiError, api, type SearchPage, send } from "./api";
import { currentReader } from "./reader";
import { postsLoaded, startLoading } from "./votes";

// Remembers results, so Back returns to the same place in the list
const remembered = new Map<string, SearchPage>();

export const forgetSearches = () => remembered.clear();

/**
 * Loads one page of results. Use it in a component with a key that changes for
 * every search, so that a late answer to an earlier one has nowhere to show.
 */
export function useSearch(q: string, page: number) {
  const key = `${page} ${q}`;
  const goingBack = useNavigationType() === "POP";
  const [results, setResults] = useState(() =>
    goingBack ? remembered.get(key) : undefined,
  );
  const [error, setError] = useState<ApiError>();

  const load = useCallback(async () => {
    setError(undefined);
    const startedAt = startLoading();
    const reader = currentReader();
    const { data, error } = await send(
      api.GET("/api/search", { params: { query: { q, page } } }),
    );
    if (reader !== currentReader()) return;
    if (data) {
      postsLoaded(data.posts, startedAt);
      remembered.set(key, data);
      setResults(data);
    } else {
      setError(error);
    }
  }, [key, q, page]);

  useEffect(() => {
    if (!results) load();
  }, [results, load]);

  return { results, error, load };
}
