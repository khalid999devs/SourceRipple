import { useState } from 'react';

type Tab = 'payload' | 'verify' | 'curl';
type Lang = 'node' | 'python' | 'java';

const CODE_EXAMPLES: Record<Tab, Record<Lang, { lines: Array<{ ln: number; content: string }> }>> = {
  verify: {
    node: {
      lines: [
        { ln: 1, content: 'import crypto from "node:crypto";' },
        { ln: 2, content: '' },
        { ln: 3, content: 'export function verify(req, secret) {' },
        { ln: 4, content: '  const ts = req.headers["x-sr-timestamp"];' },
        { ln: 5, content: '  const sig = req.headers["x-sr-signature"].slice(3);' },
        { ln: 6, content: '  const mac = crypto' },
        { ln: 7, content: '    .createHmac("sha256", secret)' },
        { ln: 8, content: '    .update(`${ts}.${req.rawBody}`)' },
        { ln: 9, content: '    .digest("hex");' },
        { ln: 10, content: '' },
        { ln: 11, content: '  const fresh = Date.now() / 1000 - Number(ts) < 300;' },
        { ln: 12, content: '  return fresh && crypto.timingSafeEqual(' },
        { ln: 13, content: '    Buffer.from(mac), Buffer.from(sig),' },
        { ln: 14, content: '  );' },
        { ln: 15, content: '}' },
      ],
    },
    python: {
      lines: [
        { ln: 1, content: 'import hmac, hashlib, time' },
        { ln: 2, content: '' },
        { ln: 3, content: 'def verify(headers, body: bytes, secret: str) -> bool:' },
        { ln: 4, content: '    ts = headers.get("x-sr-timestamp", "")' },
        { ln: 5, content: '    sig = headers.get("x-sr-signature", "")[3:]' },
        { ln: 6, content: '    mac = hmac.new(' },
        { ln: 7, content: '        secret.encode(), f"{ts}.".encode() + body, hashlib.sha256' },
        { ln: 8, content: '    ).hexdigest()' },
        { ln: 9, content: '' },
        { ln: 10, content: '    fresh = abs(time.time() - float(ts)) < 300' },
        { ln: 11, content: '    return fresh and hmac.compare_digest(mac, sig)' },
      ],
    },
    java: {
      lines: [
        { ln: 1, content: 'import javax.crypto.Mac;' },
        { ln: 2, content: 'import javax.crypto.spec.SecretKeySpec;' },
        { ln: 3, content: 'import java.security.MessageDigest;' },
        { ln: 4, content: '' },
        { ln: 5, content: 'public boolean verify(String ts, String sig, byte[] body, String secret) {' },
        { ln: 6, content: '  Mac mac = Mac.getInstance("HmacSHA256");' },
        { ln: 7, content: '  mac.init(new SecretKeySpec(secret.getBytes(), "HmacSHA256"));' },
        { ln: 8, content: '  mac.update((ts + ".").getBytes());' },
        { ln: 9, content: '  byte[] expected = mac.doFinal(body);' },
        { ln: 10, content: '  return MessageDigest.isEqual(expected, HexFormat.of().parseHex(sig.substring(3)));' },
        { ln: 11, content: '}' },
      ],
    },
  },
  payload: {
    node: {
      lines: [
        { ln: 1, content: '{' },
        { ln: 2, content: '  "event": "impact.detected",' },
        { ln: 3, content: '  "id": "evt_01JF8Q2K9X",' },
        { ln: 4, content: '  "timestamp": "2026-11-28T22:30:00Z",' },
        { ln: 5, content: '  "project": { "id": "prj_ecom", "name": "E-commerce" },' },
        { ln: 6, content: '  "dependency": { "name": "payment-service" },' },
        { ln: 7, content: '  "source": { "url": "https://docs.vendor.com/payments" },' },
        { ln: 8, content: '  "section": "payments/parameters",' },
        { ln: 9, content: '  "impact": { "id": "imp_91AbC", "status": "NEW" }' },
        { ln: 10, content: '}' },
      ],
    },
    python: {
      lines: [
        { ln: 1, content: '{' },
        { ln: 2, content: '  "event": "impact.detected",' },
        { ln: 3, content: '  "id": "evt_01JF8Q2K9X",' },
        { ln: 4, content: '  "timestamp": "2026-11-28T22:30:00Z",' },
        { ln: 5, content: '  "project": { "id": "prj_ecom", "name": "E-commerce" },' },
        { ln: 6, content: '  "dependency": { "name": "payment-service" },' },
        { ln: 7, content: '  "source": { "url": "https://docs.vendor.com/payments" },' },
        { ln: 8, content: '  "section": "payments/parameters",' },
        { ln: 9, content: '  "impact": { "id": "imp_91AbC", "status": "NEW" }' },
        { ln: 10, content: '}' },
      ],
    },
    java: {
      lines: [
        { ln: 1, content: '{' },
        { ln: 2, content: '  "event": "impact.detected",' },
        { ln: 3, content: '  "id": "evt_01JF8Q2K9X",' },
        { ln: 4, content: '  "timestamp": "2026-11-28T22:30:00Z",' },
        { ln: 5, content: '  "project": { "id": "prj_ecom", "name": "E-commerce" },' },
        { ln: 6, content: '  "dependency": { "name": "payment-service" },' },
        { ln: 7, content: '  "source": { "url": "https://docs.vendor.com/payments" },' },
        { ln: 8, content: '  "section": "payments/parameters",' },
        { ln: 9, content: '  "impact": { "id": "imp_91AbC", "status": "NEW" }' },
        { ln: 10, content: '}' },
      ],
    },
  },
  curl: {
    node: {
      lines: [
        { ln: 1, content: 'curl -fsS https://app.sourceripple.dev/api/v1/projects/prj_ecom/impacts \\' },
        { ln: 2, content: '  -H "Authorization: Bearer sr_live_..." \\' },
        { ln: 3, content: '  -H "Accept: application/json"' },
      ],
    },
    python: {
      lines: [
        { ln: 1, content: 'curl -fsS https://app.sourceripple.dev/api/v1/projects/prj_ecom/impacts \\' },
        { ln: 2, content: '  -H "Authorization: Bearer sr_live_..." \\' },
        { ln: 3, content: '  -H "Accept: application/json"' },
      ],
    },
    java: {
      lines: [
        { ln: 1, content: 'curl -fsS https://app.sourceripple.dev/api/v1/projects/prj_ecom/impacts \\' },
        { ln: 2, content: '  -H "Authorization: Bearer sr_live_..." \\' },
        { ln: 3, content: '  -H "Accept: application/json"' },
      ],
    },
  },
};

export function CodeTabs() {
  const [tab, setTab] = useState<Tab>('verify');
  const [lang, setLang] = useState<Lang>('node');

  const lines = CODE_EXAMPLES[tab][lang].lines;

  return (
    <article className="m-panel window">
      <div className="panel-head">
        <div className="win-tabs" role="tablist">
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'payload'}
            className={tab === 'payload' ? 'is-active' : undefined}
            onClick={() => setTab('payload')}
          >
            Payload
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'verify'}
            className={tab === 'verify' ? 'is-active' : undefined}
            onClick={() => setTab('verify')}
          >
            Verify
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'curl'}
            className={tab === 'curl' ? 'is-active' : undefined}
            onClick={() => setTab('curl')}
          >
            curl
          </button>
        </div>
        {tab === 'verify' && (
          <div className="seg" role="radiogroup" aria-label="Language">
            <button
              type="button"
              role="radio"
              aria-checked={lang === 'node'}
              className={lang === 'node' ? 'is-on' : undefined}
              onClick={() => setLang('node')}
            >
              Node
            </button>
            <button
              type="button"
              role="radio"
              aria-checked={lang === 'python'}
              className={lang === 'python' ? 'is-on' : undefined}
              onClick={() => setLang('python')}
            >
              Python
            </button>
            <button
              type="button"
              role="radio"
              aria-checked={lang === 'java'}
              className={lang === 'java' ? 'is-on' : undefined}
              onClick={() => setLang('java')}
            >
              Java
            </button>
          </div>
        )}
      </div>
      <pre className="code">
        {lines.map((line) => (
          <div key={line.ln} className="diff-line">
            <span className="ln">{line.ln}</span>
            <span>{line.content}</span>
          </div>
        ))}
      </pre>
      <div className="panel-foot">
        evt_01JF8Q2K9X
        <span className="hide-sm">· impact.detected · 200 · 142 ms</span>
        <span className="badge badge-emerald">DELIVERED</span>
      </div>
    </article>
  );
}
