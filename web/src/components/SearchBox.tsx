import { type SubmitEvent, useState } from "react";
import { useLocation, useNavigate } from "react-router";
import { SearchIcon } from "./icons";

/** Shows the words of the search on screen, and opens the results of a new one. */
export function SearchBox() {
  const navigate = useNavigate();
  const { key, pathname, search } = useLocation();
  const searched =
    pathname === "/search" ? (new URLSearchParams(search).get("q") ?? "") : "";
  const [words, setWords] = useState(searched);

  // Follow the address when it changes, also after Back
  const [shownKey, setShownKey] = useState(key);
  if (key !== shownKey) {
    setShownKey(key);
    setWords(searched);
  }

  function submit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    const q = words.trim();
    if (q) navigate(`/search?${new URLSearchParams({ q })}`);
  }

  return (
    <search className="search-box">
      <form onSubmit={submit}>
        <img src="/icon.svg" alt="" />
        <input
          type="search"
          aria-label="Search posts"
          placeholder="Search Readit"
          maxLength={200}
          enterKeyHint="search"
          value={words}
          onChange={(event) => setWords(event.target.value)}
        />
        <button type="submit" className="round-button" aria-label="Search">
          <SearchIcon />
        </button>
      </form>
    </search>
  );
}
