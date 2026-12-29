import type { ApiError } from "../api";

export function ErrorMessage({ error }: { error?: ApiError }) {
  return (
    error && (
      <div className="error-message" role="alert">
        {error.message}
      </div>
    )
  );
}
