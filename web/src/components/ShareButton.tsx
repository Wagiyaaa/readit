import { useEffect, useState } from "react";
import { ShareIcon } from "./icons";

async function copyAddress(path: string) {
  try {
    await navigator.clipboard.writeText(new URL(path, window.location.origin).href);
    return "Link copied";
  } catch {
    return "Couldn't copy the link";
  }
}

export function ShareButton({ path }: { path: string }) {
  const [message, setMessage] = useState("");

  useEffect(() => {
    if (!message) return;
    const timer = setTimeout(() => setMessage(""), 4000);
    return () => clearTimeout(timer);
  }, [message]);

  return (
    <>
      <button
        type="button"
        className="pill"
        onClick={async () => setMessage(await copyAddress(path))}
      >
        <ShareIcon />
        Share
      </button>
      <span role="status" className="notice">
        {message}
      </span>
    </>
  );
}
