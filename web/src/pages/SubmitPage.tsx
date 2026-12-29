import { type SubmitEvent, useEffect, useState } from "react";
import { Navigate, useNavigate } from "react-router";
import { type ApiError, api, send } from "../api";
import { ErrorMessage } from "../components/ErrorMessage";
import { Field, Problem } from "../components/Field";
import { useUser } from "../user";

const longestTitle = 300;

export function SubmitPage() {
  const { user, setUser } = useUser();
  const navigate = useNavigate();
  const [communities, setCommunities] = useState<string[]>([]);
  const [error, setError] = useState<ApiError>();
  const [sending, setSending] = useState(false);
  const [title, setTitle] = useState("");

  useEffect(() => {
    send(api.GET("/api/communities")).then(({ data, error }) => {
      setCommunities(data?.communities ?? []);
      setError(error);
    });
  }, []);

  async function submit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setSending(true);
    const { data, error } = await send(
      api.POST("/api/posts", {
        body: {
          community: String(form.get("community")),
          title: String(form.get("title")),
          body: String(form.get("body")),
        },
      }),
    );
    // After success the button stays off, because the post's page is on its way
    if (data) return navigate(`/posts/${data.id}`, { replace: true });
    setSending(false);
    setError(error);
    if (error?.code === "not-logged-in") setUser(null);
  }

  if (user === null) return <Navigate to="/login?next=/submit" replace />;
  return (
    <div className="submit-page">
      <title>Create post · Readit</title>
      <h1>Create post</h1>
      <form onSubmit={submit}>
        {!error?.fields && <ErrorMessage error={error} />}
        <div className="field">
          <label className="visually-hidden" htmlFor="community">
            Community
          </label>
          <select
            id="community"
            name="community"
            className="community-choice"
            required
            aria-invalid={!!error?.fields?.community}
            aria-describedby="community-message"
          >
            <option value="">Select a community</option>
            {communities.map((name) => (
              <option key={name} value={name}>
                r/{name}
              </option>
            ))}
          </select>
          <div className="below-field">
            <Problem id="community-message" problems={error?.fields?.community} />
          </div>
        </div>
        <Field
          label="Title"
          name="title"
          maxLength={longestTitle}
          required
          value={title}
          onChange={(event) => setTitle(event.target.value)}
          problems={error?.fields?.title}
        >
          <span className="title-length">
            {title.length}/{longestTitle}
          </span>
        </Field>
        <div className="field form-floating">
          <textarea
            id="body"
            name="body"
            className="form-control"
            placeholder=" "
            maxLength={40000}
          />
          <label htmlFor="body">Text (optional)</label>
        </div>
        <div className="form-buttons">
          <button type="submit" className="btn btn-primary" disabled={sending}>
            Post
          </button>
        </div>
      </form>
    </div>
  );
}
