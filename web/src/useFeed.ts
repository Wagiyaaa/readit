import { useCallback, useRef, useState } from "react";
import { useNavigationType } from "react-router";
import { type ApiError, api, type Post, type Sort, send } from "./api";
import { currentReader } from "./reader";
import { postsLoaded, startLoading } from "./votes";

type Feed = { posts: Post[]; cursor: string | null; started: boolean };

const emptyFeed: Feed = { posts: [], cursor: null, started: false };

// Remembers what was loaded, so Back returns to the same place in the feed
const remembered = new Map<Sort, Feed>();

export const forgetFeeds = () => remembered.clear();

/** Adds a page, skipping posts that are already showing. See decision 0007. */
export function addPage(posts: Post[], page: Post[]): Post[] {
  const shown = new Set(posts.map((post) => post.id));
  return [...posts, ...page.filter((post) => !shown.has(post.id))];
}

export function useFeed(sort: Sort) {
  const goingBack = useNavigationType() === "POP";
  const [feed, setFeed] = useState(
    () => (goingBack && remembered.get(sort)) || emptyFeed,
  );
  const [error, setError] = useState<ApiError>();
  const [loading, setLoading] = useState(false);
  const busy = useRef(false);
  const done = feed.started && feed.cursor === null;

  const loadMore = useCallback(async () => {
    if (busy.current || done) return;
    busy.current = true;
    setLoading(true);
    setError(undefined);
    const startedAt = startLoading();
    const reader = currentReader();
    const { data, error } = await send(
      api.GET("/api/feed", {
        params: { query: { sort, cursor: feed.cursor ?? undefined } },
      }),
    );
    if (reader !== currentReader()) return;
    if (data) {
      postsLoaded(data.posts, startedAt);
      const next = {
        posts: addPage(feed.posts, data.posts),
        cursor: data["next-cursor"],
        started: true,
      };
      remembered.set(sort, next);
      setFeed(next);
    } else {
      setError(error);
    }
    busy.current = false;
    setLoading(false);
  }, [sort, feed, done]);

  return { posts: feed.posts, done, error, loading, loadMore };
}
