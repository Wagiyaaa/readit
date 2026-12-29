import type { ApiError } from "../api";

export function ErrorMessage({ error }: { error?: ApiError }) {
  return (
    error && (
      <div className="alert alert-danger py-2" role="alert">
        {error.message}
      </div>
    )
  );
}
