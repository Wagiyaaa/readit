import { Link } from "react-router";

export function SignUpPanel() {
  return (
    <section className="panel sign-up-panel" aria-label="Join Readit">
      <h2>Have your say on Readit</h2>
      <Link to="/signup" className="btn">
        Sign Up
      </Link>
      <Link to="/login" className="btn">
        Log In
      </Link>
      <p>You need an account to vote, comment and post.</p>
    </section>
  );
}
