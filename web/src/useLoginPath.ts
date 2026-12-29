import { useLocation } from "react-router";

/** The login page, which then leads back to the page you are on. */
export function useLoginPath(): string {
  const { pathname, search } = useLocation();
  return `/login?next=${encodeURIComponent(pathname + search)}`;
}
