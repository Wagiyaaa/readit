import { type SubmitEvent, useState } from "react";
import { type ApiError, api, type Comment, send } from "../api";
import type { Parent } from "../thread";

type Props = {
  postId: number;
  parent: Parent;
  label: string;
  placeholder: string;
  /** Opens the box straight away, ready to type in */
  startOpen?: boolean;
  onWritten: (comment: Comment) => void;
  onCancel?: () => void;
};

/** What went wrong with one field if we know that, or else in general. */
const explain = ({ fields, message }: ApiError) =>
  fields ? Object.values(fields).flat().join(" ") : message;

function SaveError({ error }: { error: ApiError }) {
  return (
    <div className="error-message" role="alert">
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
  );
}

/** One rounded line, which opens into a box with buttons once you use it. */
export function CommentForm(props: Props) {
  const { postId, parent, startOpen = false, onWritten, onCancel } = props;
  const [open, setOpen] = useState(startOpen);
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
      close();
      onWritten(data);
    }
  }

  function close() {
    setText("");
    setError(undefined);
    setOpen(false);
  }

  function cancel() {
    if (text.trim() && !window.confirm("Throw away what you wrote?")) return;
    close();
    onCancel?.();
  }

  return (
    <form onSubmit={submit} className="comment-form">
      <div className={open ? "comment-box open" : "comment-box"}>
        <textarea
          aria-label={props.label}
          placeholder={props.placeholder}
          rows={1}
          maxLength={10000}
          required
          // biome-ignore lint/a11y/noAutofocus: a reply box opens because you asked for it
          autoFocus={startOpen}
          readOnly={sending}
          value={text}
          onFocus={() => setOpen(true)}
          onChange={(event) => setText(event.target.value)}
        />
        {open && (
          <div className="comment-box-buttons">
            <button type="button" className="pill" disabled={sending} onClick={cancel}>
              Cancel
            </button>
            <button type="submit" className="pill pill-action" disabled={sending}>
              Comment
            </button>
          </div>
        )}
      </div>
      {error && <SaveError error={error} />}
    </form>
  );
}
