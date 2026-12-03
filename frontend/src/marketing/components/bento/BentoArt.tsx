const CODE = [
  { n: 41, text: <span className="c">## payments / parameters</span> },
  { n: 42 },
  { n: 43, text: 'Send these fields in the JSON body of' },
  {
    n: 44,
    text: (
      <>
        <span className="s">POST</span> <span className="s">/v1/payments</span>.
      </>
    ),
  },
  { n: 45 },
  {
    n: 46,
    kind: 'rem',
    text: (
      <>
        - <b>customer_id</b> · string · required
      </>
    ),
  },
  {
    n: 47,
    kind: 'add',
    text: (
      <>
        + <b>customer_reference</b> · string · required
      </>
    ),
  },
  { n: 48, text: '  amount · integer · required' },
  { n: 49, text: '  currency · string · required' },
  { n: 50 },
  { n: 51, text: <span className="c">## payments / errors</span> },
  { n: 52, text: <span className="c">unchanged · 14 lines</span> },
  { n: 53 },
];

export function DiffPanel() {
  return (
    <div className="bpanel bdiff mono" aria-hidden="true">
      {CODE.map((line) => (
        <div key={line.n} className={line.kind ? `is-${line.kind}` : undefined}>
          <span className="n">{line.n}</span>
          {line.text}
        </div>
      ))}
    </div>
  );
}

export function WatchInput() {
  return (
    <div className="bwatch" aria-hidden="true">
      <svg className="bconst" viewBox="0 0 520 652" preserveAspectRatio="xMidYMid slice">
        <g stroke="rgb(110 120 255 / 35%)" fill="none">
          <path d="M40 600 L160 470 L300 520 L420 380 L510 410" />
          <path d="M160 470 L230 330 L420 380" />
          <path d="M300 520 L330 640" />
        </g>
        <g fill="rgb(170 160 255 / 60%)">
          <circle cx="160" cy="470" r="2.5" />
          <circle cx="300" cy="520" r="2.5" />
          <circle cx="420" cy="380" r="2.5" />
          <circle cx="230" cy="330" r="2" />
        </g>
      </svg>
      <div className="bwatch-field">
        <span className="mono">docs.vendor.example/payments</span>
        <span className="bwatch-btn">Watch</span>
      </div>
      <p className="bwatch-meta mono">robots.txt allowed · every 6 h · 412 KB</p>
    </div>
  );
}

export function TriageTiles() {
  return (
    <div className="btiles" aria-hidden="true">
      <div className="btile is-ghost">
        <span className="bchip is-new">New</span>
      </div>
      <div className="btile">
        <span className="bchip is-new">New</span>
        <b>payment-service</b>
        <span className="mono">parameters</span>
      </div>
      <div className="btile is-focus">
        <span className="ring-mark" />
        <span className="bchip is-investigating">Investigating</span>
      </div>
      <div className="btile">
        <span className="bchip is-resolved">Resolved</span>
        <b>meal-sync</b>
        <span className="mono">note added</span>
      </div>
    </div>
  );
}

const MAP_ROWS = [
  { name: 'payment-service', cells: ['hit', 'off', 'off'] },
  { name: 'checkout-module', cells: ['hit', 'on', 'off'] },
  { name: 'api-throttle', cells: ['off', 'off', 'on'] },
  { name: 'meal-sync', cells: ['off', 'off', 'off'], dim: true },
];

export function MapPanel() {
  return (
    <div className="bpanel bmap" aria-hidden="true">
      <div className="bmap-side">
        <div className="bmap-org">
          <span className="ring-mark" />
          Demo Org
        </div>
        <span>Sources</span>
        <span>Changes</span>
        <span className="is-active">Dependency Map</span>
        <span>Impact Inbox</span>
      </div>
      <div className="bmap-grid mono">
        <div className="bmap-row is-head">
          <span />
          <span className="is-changed">parameters</span>
          <span>errors</span>
          <span>rate-limits</span>
        </div>
        {MAP_ROWS.map((row) => (
          <div key={row.name} className={`bmap-row${row.dim ? 'is-dim' : ''}`}>
            <span>{row.name}</span>
            {row.cells.map((cell, index) => (
              <span key={index}>
                <i className={`bdot is-${cell}`} />
              </span>
            ))}
          </div>
        ))}
      </div>
    </div>
  );
}
