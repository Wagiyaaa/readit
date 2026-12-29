import { type SubmitEvent, useEffect, useState } from "react";
import { Navigate, useNavigate } from "react-router";
import { type ApiError, api, send } from "../api";
import { ErrorMessage } from "../components/ErrorMessage";
import { Field } from "../components/Field";
import { useUser } from "../user";

export function SubmitPage() {
  const { user, setUser } = useUser();
  const navigate = useNavigate();
  const [communities, setCommunities] = useState<string[]>([]);
  const [error, setError] = useState<ApiError>();
  const [sending, setSending] = useState(false);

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
    setSending(false);
    setError(error);
    if (error?.code === "not-logged-in") setUser(null);
    if (data) navigate(`/posts/${data.id}`, { replace: true });
  }

  if (user === undefined) return null;
  if (user === null) return <Navigate to="/login?next=/submit" replace />;
  return (
    <div className="panel">
      <title>Create post · Readit</title>
      <h1 className="h4 mb-3">Create a post</h1>
      <form onSubmit={submit}>
        {!error?.fields && <ErrorMessage error={error} />}
        <div className="mb-3">
          <label className="form-label" htmlFor="community">
            Community
          </label>
          <select id="community" name="community" className="form-select" required>
            <option value="">Choose a community</option>
            {communities.map((name) => (
              <option key={name}>{name}</option>
            ))}
          </select>
          {error?.fields?.community && (
            <div className="text-danger small mt-1">
              {error.fields.community.join(" ")}
            </div>
          )}
        </div>
        <Field
          label="Title"
          name="title"
          maxLength={300}
          required
          problems={error?.fields?.title}
        />
        <div className="mb-3">
          <label className="form-label" htmlFor="body">
            Text <span className="text-secondary">(optional)</span>
          </label>
          <textarea
            id="body"
            name="body"
            className="form-control"
            rows={8}
            maxLength={40000}
          />
        </div>
        <button type="submit" className="btn btn-primary" disabled={sending}>
          Post
        </button>
      </form>
    </div>
  );
}
