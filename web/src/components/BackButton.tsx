import { useLocation, useNavigate } from "react-router";
import { BackIcon } from "./icons";

/** Goes to the page before, or home if this is the first one you opened here. */
export function BackButton() {
  const navigate = useNavigate();
  const firstPage = useLocation().key === "default";
  return (
    <button
      type="button"
      className="back-button"
      aria-label="Back"
      onClick={() => (firstPage ? navigate("/") : navigate(-1))}
    >
      <BackIcon />
    </button>
  );
}
