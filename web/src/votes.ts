import { useSyncExternalStore } from "react";
import { type ApiError, api, type Comment, type Direction, type Post, send } from "./api";
import { currentReader } from "./reader";

// The one place that knows each score and the reader's vote, for posts and for
// comments. What a page keeps may be older, so pages show what is here. See
// decision 0009.

type Kind = "post" | "comment";
export type VoteTarget = {
  kind: Kind;
  item: Pick<Post, "id" | "score" | "my-vote">;
};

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

/** A post and a comment can have the same id, so the kind is part of the key. */
const keyOf = (kind: Kind, id: number) => `${kind} ${id}`;

const entries = new Map<string, Entry>();
const listeners = new Set<() => void>();
let clock = 0;

function update(key: string, entry: Omit<Entry, "changedAt">) {
  entries.set(key, { ...entry, changedAt: ++clock });
}

function tellPages() {
  for (const listener of listeners) listener();
}

/** Call before loading, and pass the answer to `postsLoaded` or `commentsLoaded`. */
export const startLoading = () => clock;

/** Uses the newly loaded scores, except where a vote changed since `startedAt`. */
function loaded(kind: Kind, items: VoteTarget["item"][], startedAt: number) {
  for (const item of items) {
    const key = keyOf(kind, item.id);
    const entry = entries.get(key);
    if (entry && (entry.sending || entry.changedAt > startedAt)) continue;
    const mine = item["my-vote"];
    update(key, { saved: { score: item.score, mine }, wanted: mine, sending: false });
  }
  tellPages();
}

export const postsLoaded = (posts: Post[], startedAt: number) =>
  loaded("post", posts, startedAt);

export const commentsLoaded = (comments: Comment[], startedAt: number) =>
  loaded("comment", comments, startedAt);

export const forgetVotes = () => entries.clear();

/** The score and arrow to show: what was chosen, even before it is saved. */
function shown({ saved, wanted }: Entry): Vote {
  return { score: saved.score + value[wanted] - value[saved.mine], mine: wanted };
}

function sendVote(kind: Kind, id: number, direction: Direction) {
  const options = { params: { path: { id } }, body: { direction } };
  return send(
    kind === "post"
      ? api.PUT("/api/posts/{id}/vote", options)
      : api.PUT("/api/comments/{id}/vote", options),
  );
}

/** Returns the error if the vote couldn't be saved. */
export async function castVote(
  { kind, item }: VoteTarget,
  wanted: Direction,
): Promise<ApiError | undefined> {
  const key = keyOf(kind, item.id);
  const before = entries.get(key);
  const saved = before?.saved ?? { score: item.score, mine: item["my-vote"] };
  update(key, { saved, wanted, sending: true });
  tellPages();
  // The loop below, started by an earlier click, will send this choice too
  if (before?.sending) return;

  const reader = currentReader();
  let direction = wanted;
  while (true) {
    const { data, error } = await sendVote(kind, item.id, direction);
    const latest = entries.get(key);
    if (!latest || reader !== currentReader()) return;
    if (!data) {
      update(key, { ...latest, wanted: latest.saved.mine, sending: false, error });
      tellPages();
      return error;
    }
    const nowSaved = { score: data.score, mine: data["my-vote"] };
    const finished = latest.wanted === nowSaved.mine;
    update(key, { ...latest, saved: nowSaved, sending: !finished });
    tellPages();
    if (finished) return;
    direction = latest.wanted;
  }
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function useVote({ kind, item }: VoteTarget): Vote & { error?: ApiError } {
  const entry = useSyncExternalStore(subscribe, () => entries.get(keyOf(kind, item.id)));
  return entry
    ? { ...shown(entry), error: entry.error }
    : { score: item.score, mine: item["my-vote"] };
}
