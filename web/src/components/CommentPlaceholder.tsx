/** Grey shapes where a comment will be. */
export function CommentPlaceholder() {
  return (
    <div className="placeholder comment-placeholder" aria-hidden>
      <div className="placeholder-picture" />
      <div className="placeholder-meta" />
      <div className="placeholder-text" />
    </div>
  );
}
