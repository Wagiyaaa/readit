import { Link } from "react-router";
import { useUser } from "../user";
import { AccountMenu } from "./AccountMenu";
import { CreateIcon } from "./icons";
import { PopupMenu } from "./Menu";
import { SearchBox } from "./SearchBox";

export function Header() {
  const { user } = useUser();
  return (
    <header className="site-header">
      <div className="header-start">
        <PopupMenu />
        <Link to="/" className="logo" aria-label="Readit">
          <img src="/icon.svg" alt="" />
          <span>readit</span>
        </Link>
      </div>
      <SearchBox />
      <div className="header-end">
        {user && (
          <>
            <Link to="/submit" className="btn create-button">
              <CreateIcon />
              <span>Create</span>
            </Link>
            <AccountMenu username={user.username} />
          </>
        )}
        {user === null && (
          <>
            <Link to="/signup" className="btn btn-grey sign-up-button">
              Sign Up
            </Link>
            <Link to="/login" className="btn btn-primary">
              Log In
            </Link>
          </>
        )}
      </div>
    </header>
  );
}
