import type { InputHTMLAttributes, ReactNode } from "react";

type Props = InputHTMLAttributes<HTMLInputElement> & {
  label: string;
  name: string;
  hint?: string;
  problems?: string[];
  /** Shows at the right, below the field */
  children?: ReactNode;
};

/** What is wrong with a field. Screen readers read it out when it appears. */
export function Problem({ id, problems }: { id: string; problems?: string[] }) {
  return (
    problems && (
      <span id={id} className="problem" role="alert">
        {problems.join(" ")}
      </span>
    )
  );
}

/** A text field with its name inside. The name moves up when there is text. */
export function Field({ label, name, hint, problems, children, ...input }: Props) {
  const messageId = `${name}-message`;
  return (
    <div className="field">
      <div className="form-floating">
        <input
          {...input}
          id={name}
          name={name}
          placeholder=" "
          className={`form-control ${problems ? "is-invalid" : ""}`}
          aria-invalid={!!problems}
          aria-describedby={problems || hint ? messageId : undefined}
        />
        <label htmlFor={name}>{label}</label>
      </div>
      <div className="below-field">
        <Problem id={messageId} problems={problems} />
        {!problems && hint && <span id={messageId}>{hint}</span>}
        {children}
      </div>
    </div>
  );
}
