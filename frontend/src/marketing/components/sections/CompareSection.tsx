import { CircleHelp, EyeOff, Mail } from 'lucide-react';
import { BrandIcon } from '@/components/shared/BrandIcon';

export function CompareSection() {
  return (
    <section className="m-section">
      <div className="m-wrap">
        <div className="m-head">
          <h2 className="m-h2">Not every change matters.</h2>
          <p className="m-text">
            Generic monitors flag any edit on a page. SourceRipple flags only the
            projects that use the part that changed.
          </p>
        </div>
        <div className="compare">
          <article className="m-panel cmp is-generic">
            <div className="panel-head">
              <span className="who">
                <Mail className="lucide" aria-hidden="true" />
                Page monitor
              </span>
              <span className="t">2h ago</span>
            </div>
            <div className="cmp-body">
              <p className="cmp-subject">
                demo.sourceripple.dev/demo/vendor/payments changed
              </p>
              <p className="cmp-meta">41 lines changed</p>
              <div className="noise">
                <div data-op="-">Last updated 28 Nov 2026</div>
                <div data-op="+">Last updated 29 Nov 2026</div>
                <div data-op="+">We use cookies to improve your experience.</div>
                <div data-op="-">customer_id · string · required</div>
                <div data-op="+">customer_reference · string · required</div>
                <div data-op="-">© 2025 Vendor, Inc.</div>
                <div data-op="+">© 2026 Vendor, Inc.</div>
                <div data-op="+">Was this page helpful?</div>
              </div>
            </div>
            <div className="panel-foot">
              <CircleHelp className="lucide" aria-hidden="true" />
              Which projects use this? Unknown.
            </div>
          </article>

          <article className="m-panel cmp is-ours">
            <div className="panel-head">
              <span className="who">
                <BrandIcon size={18} />
                SourceRipple
              </span>
              <span className="t">2h ago</span>
            </div>
            <div className="cmp-body">
              <p className="cmp-subject">
                Payments API docs <span className="subtle">›</span>{' '}
                <span className="mono">payments/parameters</span>
              </p>
              <p className="cmp-meta">1 section changed · v11 → v12</p>
              <div className="diff">
                <div className="diff-line del">
                  <span className="ln">3</span>
                  <span>
                    <del>customer_id</del> · string · required
                  </span>
                </div>
                <div className="diff-line add">
                  <span className="ln">3</span>
                  <span>
                    <ins>customer_reference</ins> · string · required
                  </span>
                </div>
              </div>
              <div className="hits">
                <div className="hit">
                  <span className="name">E-commerce</span>
                  <span className="dep">payment-service</span>
                  <span className="badge badge-amber">NEW</span>
                </div>
                <div className="hit">
                  <span className="name">Mobile Checkout</span>
                  <span className="dep">checkout-module</span>
                  <span className="badge badge-amber">NEW</span>
                </div>
                <div className="hit is-dim">
                  <span className="name">Fitness App</span>
                  <span className="dep">not affected</span>
                  <span className="t">—</span>
                </div>
              </div>
            </div>
            <div className="panel-foot">
              <EyeOff className="lucide" aria-hidden="true" />
              Timestamp, cookie banner and footer ignored
            </div>
          </article>
        </div>
      </div>
    </section>
  );
}
