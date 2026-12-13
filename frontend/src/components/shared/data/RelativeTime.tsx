import { useEffect, useState } from 'react';

const utc = new Intl.DateTimeFormat('en-GB', {
  timeZone: 'UTC',
  day: '2-digit',
  month: 'short',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
});

const units = [
  [86400, 'd'],
  [3600, 'h'],
  [60, 'm'],
  [1, 's'],
] as const;

export function RelativeTime({ at, absolute = false }: { at?: string | null; absolute?: boolean }) {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), 30_000);
    return () => window.clearInterval(timer);
  }, []);

  const date = at ? new Date(at) : null;
  if (!date || Number.isNaN(date.getTime())) {
    return <span className="font-mono text-subtle">—</span>;
  }
  const seconds = Math.trunc((now - date.getTime()) / 1000);
  const [size, unit] = units.find(([size]) => Math.abs(seconds) >= size) ?? units[3];
  const amount = Math.trunc(Math.abs(seconds) / size);
  const exact = `${utc.format(date)} UTC`;
  const relative =
    amount === 0 ? 'now' : seconds < 0 ? `in ${amount}${unit}` : `${amount}${unit} ago`;

  return (
    <time
      dateTime={date.toISOString()}
      title={exact}
      className="font-mono text-[0.92em] text-muted-foreground"
    >
      {absolute ? exact : relative}
    </time>
  );
}
