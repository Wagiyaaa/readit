/** Grey shapes where a post will be. */
export function PostPlaceholder() {
  return (
    <div className="placeholder post-placeholder" aria-hidden>
      <div className="placeholder-picture" />
      <div className="placeholder-meta" />
      <div className="placeholder-title" />
      <div className="placeholder-text" />
      <div className="placeholder-pills" />
    </div>
  );
}
