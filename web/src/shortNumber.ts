const format = new Intl.NumberFormat("en", {
  notation: "compact",
  maximumFractionDigits: 1,
});

/** 1234 becomes 1.2K, as on Reddit. */
export const shortNumber = (number: number) => format.format(number);
