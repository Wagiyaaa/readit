import { type RefObject, useEffect, useRef } from "react";
import { useLocation, useNavigationType } from "react-router";

/**
 * A link to #comments should show them, but Back returns to where you were.
 * It jumps again once they have loaded, because only then is the page long enough.
 */
export function useJumpToComments(
  section: RefObject<HTMLElement | null>,
  loaded: boolean,
) {
  const { hash } = useLocation();
  const cameBack = useNavigationType() === "POP";
  const jump = hash === "#comments" && !cameBack;
  const leftAt = useRef(0);

  useEffect(() => {
    const readerScrolled = Math.abs(window.scrollY - leftAt.current) > 1;
    if (!jump || readerScrolled) return;
    section.current?.scrollIntoView();
    leftAt.current = window.scrollY;
  }, [jump, loaded, section]);
}
