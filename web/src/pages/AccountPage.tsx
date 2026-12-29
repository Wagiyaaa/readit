import { type SubmitEvent, useState } from "react";
import { Link, Navigate, useSearchParams } from "react-router";
import { type ApiError, api, send } from "../api";
import { ErrorMessage } from "../components/ErrorMessage";
import { Field } from "../components/Field";
import { useUser } from "../user";

/** Only pages of this site, so a link can't send people elsewhere after login. */
function safePath(path: string | null): string {
  return path && /^\/(?![/\\])/.test(path) ? path : "/";
}

export function AccountPage({ mode }: { mode: "login" | "signup" }) {
  const { user, setUser } = useUser();
  const [params] = useSearchParams();
  const [error, setError] = useState<ApiError>();
  const [sending, setSending] = useState(false);
  const signingUp = mode === "signup";
  const title = signingUp ? "Sign up" : "Log in";
  const query = params.size ? `?${params}` : "";

  async function submit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const body = {
      username: String(form.get("username")),
      password: String(form.get("password")),
    };
    setSending(true);
    const { data, error } = await send(
      signingUp ? api.POST("/api/users", { body }) : api.POST("/api/session", { body }),
    );
    setSending(false);
    setError(error);
    if (data) setUser(data);
  }

  if (user) return <Navigate to={safePath(params.get("next"))} replace />;
  return (
    <div className="panel narrow">
      <title>{`${title} · Readit`}</title>
      <h1 className="h4 mb-3">{title}</h1>
      <form onSubmit={submit}>
        {!error?.fields && <ErrorMessage error={error} />}
        <Field
          label="Username"
          name="username"
          autoComplete="username"
          autoCapitalize="none"
          spellCheck={false}
          required
          hint={signingUp ? "3 to 20 letters, digits, _ or -" : undefined}
          problems={error?.fields?.username}
        />
        <Field
          label="Password"
          name="password"
          type="password"
          autoComplete={signingUp ? "new-password" : "current-password"}
          required
          hint={signingUp ? "At least 12 characters" : undefined}
          problems={error?.fields?.password}
        />
        <button type="submit" className="btn btn-primary w-100" disabled={sending}>
          {title}
        </button>
      </form>
      <p className="mt-3 mb-0 text-center small">
        {signingUp ? "Already have an account? " : "New to Readit? "}
        <Link to={(signingUp ? "/login" : "/signup") + query}>
          {signingUp ? "Log in" : "Sign up"}
        </Link>
      </p>
    </div>
  );
}
