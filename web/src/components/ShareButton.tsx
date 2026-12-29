import { useEffect, useRef, useState } from "react";
import { ShareIcon } from "./icons";

/** A new one for every press, so that the time starts again. */
type Notice = { copied: boolean };

/** Takes away the message of the post that was shared last. */
let closeLast = () => {};

async function copy(address: string) {
  try {
    await navigator.clipboard.writeText(address);
    return true;
  } catch {
    return false;
  }
}

export function ShareButton({ path }: { path: string }) {
  const address = new URL(path, window.location.origin).href;
  const [notice, setNotice] = useState<Notice>();
  const button = useRef<HTMLButtonElement>(null);

  // The address stays until you close it, so there is time to copy it by hand
  useEffect(() => {
    if (!notice?.copied) return;
    const timer = setTimeout(() => setNotice(undefined), 4000);
    return () => clearTimeout(timer);
  }, [notice]);

  async function share() {
    const copied = await copy(address);
    closeLast();
    closeLast = () => setNotice(undefined);
    setNotice({ copied });
  }

  function close() {
    setNotice(undefined);
    button.current?.focus();
  }

  return (
    <>
      <button ref={button} type="button" className="pill" onClick={share}>
        <ShareIcon />
        Share
      </button>
      <div className="notice">
        <span role="status">
          {notice && (notice.copied ? "Link copied" : "Couldn't copy the link")}
        </span>
        {notice?.copied === false && (
          <>
            <input
              readOnly
              aria-label="Link to the post"
              value={address}
              onFocus={(event) => event.target.select()}
            />
            <button type="button" onClick={close}>
              Close
            </button>
          </>
        )}
      </div>
    </>
  );
}
