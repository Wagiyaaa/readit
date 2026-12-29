// How many --picture colours there are in styles/_colors.scss
const colors = 8;

function colorOf(name: string) {
  let sum = 0;
  for (const letter of name) sum = (sum * 17 + letter.charCodeAt(0)) % 997;
  return `var(--picture-${(sum % colors) + 1})`;
}

/** Stands in for a photo: the first letter, on a colour that goes with the name. */
export function Picture({ name }: { name: string }) {
  return (
    <span className="picture" style={{ background: colorOf(name) }} aria-hidden>
      {name.charAt(0).toUpperCase()}
    </span>
  );
}
