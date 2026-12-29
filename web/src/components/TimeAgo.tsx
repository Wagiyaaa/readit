import { timeAgo } from "../timeAgo";

const fullTime = new Intl.DateTimeFormat(undefined, {
  dateStyle: "medium",
  timeStyle: "medium",
});

/** How long ago it was. The exact time shows when you point at it. */
export function TimeAgo({ date, short = false }: { date: string; short?: boolean }) {
  return (
    <time dateTime={date} title={fullTime.format(new Date(date))}>
      {timeAgo(date, short)}
    </time>
  );
}
