const PROJECTS = [
  { initials: 'PS', name: 'payment-service', group: 'Checkout API', status: 'new' },
  { initials: 'CM', name: 'checkout-module', group: 'Mobile Checkout', status: 'investigating' },
  { initials: 'AT', name: 'api-throttle', group: 'Platform', status: null },
  { initials: 'MS', name: 'meal-sync', group: 'Fitness App', status: null },
] as const;

const STATUS_LABEL = { new: 'New', investigating: 'Investigating' } as const;

const STAGE_LABEL =
  'Example: a change to payments/parameters on a vendor docs page. One of 41 lines matters, and it flags payment-service and checkout-module.';

export function HeroStage() {
  return (
    <div className="hstage" role="img" aria-label={STAGE_LABEL}>
      <div className="hstage-cards">
        <div className="hcard">
          <div className="hcard-head">
            <span>Affected projects</span>
            <span className="mono">parameters</span>
          </div>
          {PROJECTS.map((project) => (
            <div key={project.name} className="hrow">
              <span className="hwho">
                <span className="hav">{project.initials}</span>
                <span>
                  <span className="hname">{project.name}</span>
                  <span className="hgroup">{project.group}</span>
                </span>
              </span>
              {project.status ? (
                <span className={`hchip is-${project.status}`}>{STATUS_LABEL[project.status]}</span>
              ) : (
                <span className="htag">not affected</span>
              )}
            </div>
          ))}
        </div>

        <div className="hcard">
          <div className="hchange">
            <div className="hurl">
              <span className="hurl-dot" />
              docs.vendor.example/payments
            </div>
            <div className="hcount">
              <span>1 of 41</span>
              <span className="hchip is-matter">lines matter</span>
            </div>
          </div>
          <div className="hrow mono is-del">
            <span>
              <b>− customer_id</b> · string
            </span>
          </div>
          <div className="hrow mono is-add">
            <span>
              <b>+ customer_reference</b> · string
            </span>
          </div>
          <div className="hrow">
            <span>
              <span className="hname">Footer, cookie banner</span>
              <span className="hgroup">39 lines ignored</span>
            </span>
          </div>
        </div>

        <div className="hcard is-skeleton">
          <div className="sk-head">
            <i className="sk-dot" />
            <i className="sk" style={{ width: 80 }} />
            <i className="sk" style={{ width: 60 }} />
          </div>
          <i className="sk" style={{ width: '85%', marginTop: 34 }} />
          <i className="sk" style={{ width: '95%' }} />
          <i className="sk" style={{ width: '55%' }} />
          <i className="sk" style={{ width: '90%', marginTop: 40 }} />
          <i className="sk" style={{ width: '62%' }} />
        </div>
      </div>

      <div className="hstage-cover" />
      <div className="hbeam-soft" />
      <div className="hbeam" />
      <div className="hline" />
      <div className="hknob">
        <span className="ring-mark" />
      </div>
    </div>
  );
}
