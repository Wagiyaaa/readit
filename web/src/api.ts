import createClient from "openapi-fetch";
import type { components, paths } from "./api-types";

type Schemas = components["schemas"];
export type User = Schemas["readit.api.schemas.User"];
export type Post = Schemas["readit.api.schemas.Post"];
export type FeedPage = Schemas["readit.api.schemas.FeedPage"];
export type Comment = Schemas["readit.api.schemas.Comment"];
export type CommentPage = Schemas["readit.api.schemas.CommentPage"];
export type SearchPage = Schemas["readit.api.schemas.SearchPage"];
export type ApiError = Schemas["readit.api.schemas.ApiError"];
export type Direction = Post["my-vote"];
export type Sort = "hot" | "new";
export type CommentSort = "best" | "top" | "new";

// Paths, parameters and answers are checked against docs/openapi.json
export const api = createClient<paths>();

export const offline: ApiError = {
  code: "server-error",
  message: "Couldn't reach Readit. Check your connection and try again.",
};

/** Turns a failed connection into an ordinary error answer. */
export async function send<T>(
  request: Promise<{ data?: T; error?: ApiError }>,
): Promise<{ data?: T; error?: ApiError }> {
  try {
    return await request;
  } catch {
    return { error: offline };
  }
}
