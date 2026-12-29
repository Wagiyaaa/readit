import { type SubmitEvent, useId, useState } from "react";
import { type ApiError, api, type Comment, send } from "../api";
import type { Parent } from "../thread";

type Props = {
  postId: number;
  parent: Parent;
  label: string;
  button: string;
  autoFocus?: boolean;
  onWritten: (comment: Comment) => void;
  onCancel?: () => void;
};

/** What went wrong with one field if we know that, or else in general. */
const explain = ({ fields, message }: ApiError) =>
  fields ? Object.values(fields).flat().join(" ") : message;

export function CommentForm(props: Props) {
  const { postId, parent, onWritten } = props;
  const id = useId();
  const [text, setText] = useState("");
  const [error, setError] = useState<ApiError>();
  const [sending, setSending] = useState(false);

  async function submit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    if (sending) return;
    setSending(true);
    const { data, error } = await send(
      api.POST("/api/posts/{id}/comments", {
        params: { path: { id: postId } },
        body: { body: text, "parent-id": parent ?? undefined },
      }),
    );
    setSending(false);
    setError(error);
    if (data) {
      setText("");
      onWritten(data);
    }
  }

  return (
    <form onSubmit={submit} className="mt-2 mb-3">
      <label className="form-label" htmlFor={id}>
        {props.label}
      </label>
      <textarea
        id={id}
        className="form-control mb-2"
        rows={3}
        maxLength={10000}
        required
        // biome-ignore lint/a11y/noAutofocus: a reply box opens because you asked for it
        autoFocus={props.autoFocus}
        readOnly={sending}
        value={text}
        onChange={(event) => setText(event.target.value)}
      />
      {error && (
        <div className="alert alert-danger py-2" role="alert">
          Your comment wasn't saved. {explain(error)}
          {/* In a new tab, because leaving this page would lose the text */}
          {error.code === "not-logged-in" && (
            <>
              {" "}
              <a href="/login" target="_blank" rel="noreferrer">
                Log in (opens a new tab)
              </a>
              , then try again here.
            </>
          )}
        </div>
      )}
      <button type="submit" className="btn btn-sm btn-primary" disabled={sending}>
        {props.button}
      </button>
      {props.onCancel && (
        <button type="button" className="btn btn-sm btn-link" onClick={props.onCancel}>
          Cancel
        </button>
      )}
    </form>
  );
}
