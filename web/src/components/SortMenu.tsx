import { Link } from "react-router";
import type { CommentSort } from "../api";
import { useClosingPopover } from "../useClosingPopover";
import { ChevronIcon } from "./icons";

export const sorts: Record<CommentSort, string> = {
  best: "Best",
  top: "Top",
  new: "New",
};

/** The order is part of the address, so it survives a reload and can be shared. */
const addressOf = (postId: number, sort: CommentSort) =>
  `/posts/${postId}${sort === "best" ? "" : `?sort=${sort}`}`;

export function SortMenu({ postId, sort }: { postId: number; sort: CommentSort }) {
  const menu = useClosingPopover();
  return (
    <div className="sort-comments">
      <span aria-hidden>Sort by:</span>
      <button
        type="button"
        className="text-button"
        aria-label={`Sort by: ${sorts[sort]}`}
        popoverTarget="sort-menu"
      >
        {sorts[sort]}
        <ChevronIcon />
      </button>
      <div ref={menu} id="sort-menu" className="floating-menu sort-menu" popover="auto">
        <nav aria-label="Sort comments">
          {(Object.keys(sorts) as CommentSort[]).map((name) => (
            <Link
              key={name}
              to={addressOf(postId, name)}
              className="menu-item"
              aria-current={sort === name ? "page" : undefined}
              preventScrollReset
            >
              {sorts[name]}
            </Link>
          ))}
        </nav>
      </div>
    </div>
  );
}
