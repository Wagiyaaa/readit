import { useEffect, useRef, useState } from "react";
import { Link, useLocation } from "react-router";
import { About } from "./About";
import { ChevronIcon, CodeIcon, HomeIcon, MenuIcon } from "./icons";

function MenuLinks() {
  const atHome = useLocation().pathname === "/";
  return (
    <nav aria-label="Main">
      <Link to="/" className="menu-item" aria-current={atHome ? "page" : undefined}>
        <HomeIcon filled={atHome} />
        Home
      </Link>
      <details open>
        <summary className="small-heading">
          Resources
          <ChevronIcon />
        </summary>
        <a href="https://github.com/Wagiyaaa/readit" className="menu-item">
          <CodeIcon />
          Source code
        </a>
      </details>
    </nav>
  );
}

const foldedKey = "menu-folded";

/** The menu beside the page, on wide screens. */
export function SideMenu() {
  const [folded, setFolded] = useState(() => localStorage.getItem(foldedKey) === "yes");

  function toggle() {
    localStorage.setItem(foldedKey, folded ? "no" : "yes");
    setFolded(!folded);
  }

  return (
    <div className={folded ? "side-menu folded" : "side-menu"}>
      <button
        type="button"
        className="fold-button"
        aria-label="Menu"
        aria-expanded={!folded}
        aria-controls="side-menu-links"
        onClick={toggle}
      >
        <MenuIcon />
      </button>
      <div id="side-menu-links" className="side-menu-links" hidden={folded}>
        <MenuLinks />
      </div>
    </div>
  );
}

/** The same menu behind a button, on small screens. */
export function PopupMenu() {
  const menu = useRef<HTMLDivElement>(null);
  const { key } = useLocation();

  // Close it after following a link, which changes the key
  useEffect(() => menu.current?.hidePopover(), [key]);

  return (
    <>
      <button
        type="button"
        className="round-button popup-menu-button"
        aria-label="Menu"
        popoverTarget="popup-menu"
      >
        <MenuIcon />
      </button>
      <div ref={menu} id="popup-menu" className="popup-menu" popover="auto">
        <MenuLinks />
        <div className="popup-menu-about">
          <About />
        </div>
      </div>
    </>
  );
}
