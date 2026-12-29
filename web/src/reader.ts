/**
 * Changes every time someone logs in or out. Answers that were asked for by an
 * earlier reader hold that person's votes, so they must be thrown away.
 */
let reader = 0;

export const currentReader = () => reader;

export function changeReader() {
  reader++;
}
