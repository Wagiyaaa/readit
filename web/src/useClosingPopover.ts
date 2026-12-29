import { useEffect, useRef } from "react";
import { useLocation } from "react-router";

/**
 * For a menu in a popover. The browser closes it after Escape or a click beside it.
 * This also closes it after you follow a link, or move out of it with Tab.
 */
export function useClosingPopover() {
  const popover = useRef<HTMLDivElement>(null);
  const { key } = useLocation(); // changes with every visit

  useEffect(() => {
    if (key) popover.current?.hidePopover();
  }, [key]);

  useEffect(() => {
    function closeIfOutside({ target }: FocusEvent) {
      const menu = popover.current;
      if (!menu || !(target instanceof Element) || menu.contains(target)) return;
      const itsButton = target.getAttribute("popovertarget") === menu.id;
      if (!itsButton) menu.hidePopover();
    }
    document.addEventListener("focusin", closeIfOutside);
    return () => document.removeEventListener("focusin", closeIfOutside);
  }, []);

  return popover;
}
