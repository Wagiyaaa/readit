import {
  createContext,
  type ReactNode,
  useCallback,
  useContext,
  useEffect,
  useState,
} from "react";
import { api, send, type User } from "./api";
import { rememberLoggedIn } from "./lastVisit";
import { changeReader } from "./reader";
import { forgetFeeds } from "./useFeed";
import { forgetSearches } from "./useSearch";
import { forgetVotes } from "./votes";

type UserState = {
  /** undefined while we don't know yet, null when logged out */
  user: User | null | undefined;
  setUser: (user: User | null) => void;
};

const UserContext = createContext<UserState | null>(null);

export function UserProvider({ children }: { children: ReactNode }) {
  const [user, setUserState] = useState<User | null>();
  const setUser = useCallback((next: User | null) => {
    // Votes on screen and in memory belong to the previous reader
    changeReader();
    forgetFeeds();
    forgetSearches();
    forgetVotes();
    setUserState(next);
  }, []);

  useEffect(() => {
    send(api.GET("/api/me")).then(({ data }) =>
      // Keep the newer answer if someone logged in while this was loading
      setUserState((current) => (current === undefined ? (data ?? null) : current)),
    );
  }, []);

  useEffect(() => {
    if (user !== undefined) rememberLoggedIn(user !== null);
  }, [user]);

  return <UserContext value={{ user, setUser }}>{children}</UserContext>;
}

export function useUser(): UserState {
  const state = useContext(UserContext);
  if (!state) throw new Error("useUser needs a UserProvider");
  return state;
}
