import { useState } from "react";
import { Link, Outlet, ScrollRestoration, useNavigate } from "react-router";
import { api, send } from "../api";
import { useUser } from "../user";

function LogOutButton() {
  const { setUser } = useUser();
  const navigate = useNavigate();
  const [failed, setFailed] = useState(false);

  async function logOut() {
    const { error } = await send(api.DELETE("/api/session"));
    setFailed(!!error);
    if (!error) {
      setUser(null);
      navigate("/");
    }
  }

  return (
    <button type="button" className="btn btn-sm btn-link" onClick={logOut}>
      {failed ? "Log out failed. Try again" : "Log out"}
    </button>
  );
}

function Header() {
  const { user } = useUser();
  return (
    <header className="site-header">
      <div className="container-lg">
        <Link to="/" className="logo">
          <img src="/icon.svg" alt="" />
          readit
        </Link>
        {user && (
          <>
            <Link to="/submit" className="btn btn-sm btn-primary">
              Create post
            </Link>
            <span className="username small">{user.username}</span>
            <LogOutButton />
          </>
        )}
        {user === null && (
          <>
            <Link to="/login" className="btn btn-sm btn-link">
              Log in
            </Link>
            <Link to="/signup" className="btn btn-sm btn-primary">
              Sign up
            </Link>
          </>
        )}
      </div>
    </header>
  );
}

export function Layout() {
  return (
    <>
      <Header />
      <div className="container-lg layout">
        <main>
          <Outlet />
        </main>
        <aside className="panel about small">
          <h2 className="h6">About Readit</h2>
          <p className="mb-0">
            A learning project that copies how Reddit works. It isn't affiliated with
            Reddit.
          </p>
        </aside>
      </div>
      <ScrollRestoration />
    </>
  );
}
