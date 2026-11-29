function level(commits: number): string | undefined {
  if (commits === 0) {
    return undefined;
  }
  if (commits === 1) {
    return 'l1';
  }
  return commits <= 3 ? 'l2' : 'l3';
}

export function ActivityGrid({ weeks }: { weeks: number[][] }) {
  return (
    <div
      className="activity-grid"
      role="img"
      aria-label={`Commit activity over the last ${weeks.length} weeks`}
    >
      {weeks.flatMap((days, week) =>
        days.map((commits, day) => <i key={`${week}-${day}`} className={level(commits)} />),
      )}
    </div>
  );
}
