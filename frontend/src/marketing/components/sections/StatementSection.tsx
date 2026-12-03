const PILLARS = [
  {
    title: 'Section-level diffs',
    text: 'See the exact field that moved, with the version before and after, not a wall of changed HTML.',
    art: (
      <svg viewBox="0 0 250 200" fill="none" stroke="var(--fig)" strokeWidth="1.2">
        <rect x="40" y="20" width="170" height="160" rx="8" />
        <path d="M58 46h90M58 62h120M58 78h70M58 162h100" />
        <rect
          x="52"
          y="96"
          width="146"
          height="22"
          rx="3"
          stroke="var(--rose)"
          strokeOpacity=".6"
        />
        <rect
          x="52"
          y="124"
          width="146"
          height="22"
          rx="3"
          stroke="var(--emerald)"
          strokeOpacity=".7"
        />
        <path d="M62 107h80M62 135h96" stroke="var(--fig-strong)" />
      </svg>
    ),
  },
  {
    title: 'Dependency mapping',
    text: 'Say once which services rely on which sections. Every later change finds its own owners.',
    art: (
      <svg viewBox="0 0 250 200" fill="none" stroke="var(--fig)" strokeWidth="1.2">
        <rect
          x="20"
          y="80"
          width="70"
          height="40"
          rx="6"
          stroke="var(--primary)"
          strokeOpacity=".8"
        />
        <rect x="160" y="30" width="70" height="34" rx="6" />
        <rect x="160" y="83" width="70" height="34" rx="6" />
        <rect x="160" y="136" width="70" height="34" rx="6" />
        <path
          d="M90 100c35 0 35-53 70-53M90 100h70M90 100c35 0 35 53 70 53"
          stroke="var(--primary)"
          strokeOpacity=".5"
        />
        <path d="M175 47h40M175 100h30M175 153h36" stroke="var(--fig-strong)" />
      </svg>
    ),
  },
  {
    title: 'Impact triage',
    text: 'Every impact gets a status, a note and a full history, so nothing is fixed twice or missed.',
    art: (
      <svg viewBox="0 0 250 200" fill="none" stroke="var(--fig)" strokeWidth="1.2">
        <rect x="35" y="30" width="180" height="140" rx="8" />
        <circle cx="58" cy="60" r="6" stroke="var(--primary)" />
        <circle cx="58" cy="92" r="6" stroke="var(--amber)" />
        <circle
          cx="58"
          cy="124"
          r="6"
          fill="var(--emerald)"
          fillOpacity=".5"
          stroke="var(--emerald)"
        />
        <path d="M76 60h100M76 92h80M76 124h110" />
        <path d="M35 76h180M35 108h180M35 140h180" stroke="var(--hairline)" />
      </svg>
    ),
  },
];

export function StatementSection() {
  return (
    <section className="statement" id="product">
      <div className="m-wrap">
        <h2 className="m-h2">
          Not every change matters.{' '}
          <span className="muted">
            SourceRipple splits each page into sections, so a footer edit never reads as an API
            change, and only the teams that depend on a section hear about it.
          </span>
        </h2>
        <div className="pillars">
          {PILLARS.map((pillar) => (
            <div key={pillar.title}>
              <div className="fig" aria-hidden="true">
                {pillar.art}
              </div>
              <h3 className="m-h3">{pillar.title}</h3>
              <p>{pillar.text}</p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
