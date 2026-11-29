function computeCells(): number[] {
  let seed = 7;
  const result: number[] = [];
  for (let i = 0; i < 252; i++) {
    seed = (seed * 9301 + 49297) % 233280;
    const roll = seed / 233280;
    const week = Math.floor(i / 7);
    const busy = week > 26 ? 0.62 : week > 18 ? 0.3 : 0.08;
    const level = roll > busy ? 0 : roll > busy * 0.55 ? 1 : roll > busy * 0.2 ? 2 : 3;
    result.push(level);
  }
  return result;
}

const CELLS = computeCells();

export function ActivityGrid() {
  return (
    <div
      className="activity-grid"
      aria-label="Commit activity over the last 36 weeks"
      role="img"
    >
      {CELLS.map((level, i) => (
        <i key={i} className={level ? `l${level}` : undefined} />
      ))}
    </div>
  );
}
