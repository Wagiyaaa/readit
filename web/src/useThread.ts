import { useCallback, useEffect, useRef, useState } from "react";
import { type ApiError, api, type Comment, type CommentSort, send } from "./api";
import { currentReader } from "./reader";
import {
  addAnswer,
  addWritten,
  countDirectReplies,
  emptyThread,
  markDeleted,
  type Parent,
  positionOf,
  type Thread,
} from "./thread";
import { commentsLoaded, startLoading } from "./votes";

/** A post's comments. Starts afresh when `sort` changes. */
export function useThread(postId: number, sort: CommentSort) {
  const [thread, setThread] = useState(emptyThread);
  const [error, setError] = useState<ApiError>();
  // The newest thread, also for a request that began before the last change
  const latest = useRef(thread);
  // Goes up when the order changes, so late answers in the old one can be dropped
  const visit = useRef(0);

  const change = useCallback((next: Thread) => {
    latest.current = next;
    setThread(next);
  }, []);

  /** Loads the next replies to one comment. Returns the error if it couldn't. */
  const loadReplies = useCallback(
    async (parent: Parent): Promise<ApiError | undefined> => {
      const reader = currentReader();
      const thisVisit = visit.current;
      let { skip } = positionOf(latest.current, parent);
      while (true) {
        const startedAt = startLoading();
        const { data, error } = await send(
          api.GET("/api/posts/{id}/comments", {
            params: {
              path: { id: postId },
              query: { sort, skip, parent: parent ?? undefined },
            },
          }),
        );
        if (reader !== currentReader() || thisVisit !== visit.current) return;
        if (!data) return error;
        commentsLoaded(data.comments, startedAt);
        const known = latest.current.comments;
        change(addAnswer(latest.current, parent, skip, data));
        // An answer can hold only comments we have, with new ones after them
        if (data.hidden === 0 || data.comments.some(({ id }) => !known.has(id))) return;
        skip += countDirectReplies(data, parent);
      }
    },
    [postId, sort, change],
  );

  const loadFirst = useCallback(async () => {
    const thisVisit = visit.current;
    setError(undefined);
    const problem = await loadReplies(null);
    if (thisVisit === visit.current) setError(problem);
  }, [loadReplies]);

  useEffect(() => {
    change(emptyThread);
    loadFirst();
    return () => {
      visit.current++;
    };
  }, [change, loadFirst]);

  return {
    thread,
    error,
    loadFirst,
    loadReplies,
    addComment: (comment: Comment) => change(addWritten(latest.current, comment)),
    markDeleted: (id: number) => change(markDeleted(latest.current, id)),
  };
}
