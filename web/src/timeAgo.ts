const units: [Intl.RelativeTimeFormatUnit, number][] = [
  ["year", 365 * 86400],
  ["month", 30 * 86400],
  ["day", 86400],
  ["hour", 3600],
  ["minute", 60],
];

const usual = new Intl.RelativeTimeFormat("en", { style: "short" });
const shorter = new Intl.RelativeTimeFormat("en", { style: "narrow" });

/** "5 hr. ago", or "5h ago" if `short`. */
export function timeAgo(date: string, short = false): string {
  const seconds = (Date.now() - new Date(date).getTime()) / 1000;
  const unit = units.find(([, size]) => seconds >= size);
  const format = short ? shorter : usual;
  return unit ? format.format(-Math.floor(seconds / unit[1]), unit[0]) : "just now";
}
