import { useSyncExternalStore } from "react";
import { type ApiError, api, type Direction, type Post, send } from "./api";
import { currentReader } from "./reader";

// The one place that knows each post's score and the reader's vote. A post kept
// by a page may be older, so pages show what is here. See decision 0009.

type Vote = { score: number; mine: Direction };
type Entry = {
  /** What the server last told us */
  saved: Vote;
  /** What the reader last chose */
  wanted: Direction;
  sending: boolean;
  error?: ApiError;
  changedAt: number;
};

const value: Record<Direction, number> = { up: 1, none: 0, down: -1 };

const entries = new Map<number, Entry>();
const listeners = new Set<() => void>();
let clock = 0;

function update(id: number, entry: Omit<Entry, "changedAt">) {
  entries.set(id, { ...entry, changedAt: ++clock });
  for (const listener of listeners) listener();
}

/** Call before loading posts, and pass the answer to `postsLoaded`. */
export const startLoading = () => clock;

/** Uses the newly loaded scores, except where a vote changed since `startedAt`. */
export function postsLoaded(posts: Post[], startedAt: number) {
  for (const post of posts) {
    const entry = entries.get(post.id);
    if (entry && (entry.sending || entry.changedAt > startedAt)) continue;
    const mine = post["my-vote"];
    update(post.id, { saved: { score: post.score, mine }, wanted: mine, sending: false });
  }
}

export const forgetVotes = () => entries.clear();

/** The score and arrow to show: what was chosen, even before it is saved. */
function shown({ saved, wanted }: Entry): Vote {
  return { score: saved.score + value[wanted] - value[saved.mine], mine: wanted };
}

/** Returns the error if the vote couldn't be saved. */
export async function castVote(
  post: Post,
  wanted: Direction,
): Promise<ApiError | undefined> {
  const id = post.id;
  const before = entries.get(id);
  const saved = before?.saved ?? { score: post.score, mine: post["my-vote"] };
  update(id, { saved, wanted, sending: true });
  // The loop below, started by an earlier click, will send this choice too
  if (before?.sending) return;

  const reader = currentReader();
  let direction = wanted;
  while (true) {
    const { data, error } = await send(
      api.PUT("/api/posts/{id}/vote", { params: { path: { id } }, body: { direction } }),
    );
    const latest = entries.get(id);
    if (!latest || reader !== currentReader()) return;
    if (!data) {
      update(id, { ...latest, wanted: latest.saved.mine, sending: false, error });
      return error;
    }
    const nowSaved = { score: data.score, mine: data["my-vote"] };
    const finished = latest.wanted === nowSaved.mine;
    update(id, { ...latest, saved: nowSaved, sending: !finished });
    if (finished) return;
    direction = latest.wanted;
  }
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function useVote(post: Post): Vote & { error?: ApiError } {
  const entry = useSyncExternalStore(subscribe, () => entries.get(post.id));
  return entry
    ? { ...shown(entry), error: entry.error }
    : { score: post.score, mine: post["my-vote"] };
}
