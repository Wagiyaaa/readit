import type { InputHTMLAttributes } from "react";

type Props = InputHTMLAttributes<HTMLInputElement> & {
  label: string;
  name: string;
  hint?: string;
  problems?: string[];
};

export function Field({ label, name, hint, problems, ...input }: Props) {
  const messageId = `${name}-message`;
  const message = problems?.join(" ") ?? hint;
  return (
    <div className="field">
      <label className="form-label" htmlFor={name}>
        {label}
      </label>
      <input
        {...input}
        id={name}
        name={name}
        className={`form-control ${problems ? "is-invalid" : ""}`}
        aria-invalid={!!problems}
        aria-describedby={message ? messageId : undefined}
      />
      {message && (
        <div id={messageId} className={problems ? "invalid-feedback" : "form-text"}>
          {message}
        </div>
      )}
    </div>
  );
}
