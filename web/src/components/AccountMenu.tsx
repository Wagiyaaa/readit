import { useState } from "react";
import { useNavigate } from "react-router";
import { api, send } from "../api";
import { useClosingPopover } from "../useClosingPopover";
import { useUser } from "../user";
import { LogOutIcon } from "./icons";
import { Picture } from "./Picture";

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
    <button type="button" className="menu-item" onClick={logOut}>
      <LogOutIcon />
      {failed ? "Log out failed. Try again" : "Log out"}
    </button>
  );
}

export function AccountMenu({ username }: { username: string }) {
  const menu = useClosingPopover();
  return (
    <>
      <button
        type="button"
        className="round-button"
        aria-label="Account menu"
        popoverTarget="account-menu"
      >
        <Picture name={username} />
      </button>
      <div
        ref={menu}
        id="account-menu"
        className="floating-menu account-menu"
        popover="auto"
      >
        <div className="account-name">
          <Picture name={username} />
          <span>{username}</span>
        </div>
        <LogOutButton />
      </div>
    </>
  );
}
