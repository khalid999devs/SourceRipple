import { Fragment, useState } from 'react';

import { Badge } from '@/components/ui/display/badge';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/display/tabs';

const PAYLOAD = `{
  "event": "impact.detected",
  "id": "evt_01JF8Q2K9X",
  "timestamp": "2026-11-28T22:30:00Z",
  "project": { "id": "prj_ecom", "name": "E-commerce" },
  "dependency": { "name": "payment-service" },
  "source": { "url": "https://docs.vendor.com/payments" },
  "section": "payments/parameters",
  "impact": { "id": "imp_91AbC", "status": "NEW" }
}`;

const CURL = `curl -fsS https://app.sourceripple.dev/api/v1/projects/prj_ecom/impacts \\
  -H "Authorization: Bearer sr_live_..." \\
  -H "Accept: application/json"`;

const VERIFY = [
  {
    value: 'node',
    label: 'Node',
    code: `import crypto from "node:crypto";

export function verify(req, secret) {
  const ts = req.headers["x-sr-timestamp"];
  const sig = req.headers["x-sr-signature"].slice(3);
  const mac = crypto
    .createHmac("sha256", secret)
    .update(\`\${ts}.\${req.rawBody}\`)
    .digest("hex");

  const fresh = Date.now() / 1000 - Number(ts) < 300;
  return fresh && crypto.timingSafeEqual(
    Buffer.from(mac), Buffer.from(sig),
  );
}`,
  },
  {
    value: 'python',
    label: 'Python',
    code: `import hmac, hashlib, time

def verify(headers, body: bytes, secret: str) -> bool:
    ts = headers.get("x-sr-timestamp", "")
    sig = headers.get("x-sr-signature", "")[3:]
    mac = hmac.new(
        secret.encode(), f"{ts}.".encode() + body, hashlib.sha256
    ).hexdigest()

    fresh = abs(time.time() - float(ts)) < 300
    return fresh and hmac.compare_digest(mac, sig)`,
  },
  {
    value: 'java',
    label: 'Java',
    code: `import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.util.HexFormat;

boolean verify(String ts, String sig, byte[] body, String secret) throws Exception {
  Mac mac = Mac.getInstance("HmacSHA256");
  mac.init(new SecretKeySpec(secret.getBytes(), "HmacSHA256"));
  mac.update((ts + ".").getBytes());
  byte[] expected = mac.doFinal(body);
  return MessageDigest.isEqual(expected, HexFormat.of().parseHex(sig.substring(3)));
}`,
  },
];

const TOKEN =
  /("(?:[^"\\]|\\.)*"|`[^`]*`|\b(?:import|from|export|function|const|return|def|and|boolean|byte|new|throws)\b|\b\d+\b)/g;

function tokenClass(token: string): string {
  if (/^["`]/.test(token)) {
    return 's';
  }
  return /^\d/.test(token) ? 'n' : 'k';
}

function Code({ source }: { source: string }) {
  return (
    <pre className="code">
      {source.split('\n').map((line, index) => (
        <Fragment key={index}>
          <span className="ln">{index + 1}</span>
          {line.split(TOKEN).map((part, partIndex) =>
            partIndex % 2 === 1 ? (
              <span key={partIndex} className={tokenClass(part)}>
                {part}
              </span>
            ) : (
              part
            ),
          )}
          {'\n'}
        </Fragment>
      ))}
    </pre>
  );
}

const WINDOW_TAB =
  '-mb-px h-auto rounded-none border-b border-transparent px-0 text-[14px] font-medium text-muted-foreground data-[state=active]:border-primary data-[state=active]:bg-transparent data-[state=active]:text-foreground';

const LANGUAGE_TAB =
  'h-[26px] rounded-[6px] px-[10px] text-[12px] font-medium text-muted-foreground data-[state=active]:bg-surface-3 data-[state=active]:text-foreground data-[state=active]:shadow-card';

export function CodeTabs() {
  const [tab, setTab] = useState('verify');

  return (
    <Tabs value={tab} onValueChange={setTab} className="m-panel window relative gap-0">
      <div className="panel-head">
        <TabsList
          aria-label="Webhook example"
          className="h-full items-stretch gap-[20px] rounded-none border-0 bg-transparent p-0"
        >
          <TabsTrigger value="payload" className={WINDOW_TAB}>
            Payload
          </TabsTrigger>
          <TabsTrigger value="verify" className={WINDOW_TAB}>
            Verify
          </TabsTrigger>
          <TabsTrigger value="curl" className={WINDOW_TAB}>
            curl
          </TabsTrigger>
        </TabsList>
      </div>
      <TabsContent value="payload" className="flex">
        <Code source={PAYLOAD} />
      </TabsContent>
      <TabsContent value="verify" className="flex">
        <Tabs defaultValue="node" className="contents">
          <TabsList
            aria-label="Language"
            className="absolute top-[8px] right-[20px] h-auto gap-0 rounded-[8px] border-border bg-surface-2 p-[2px] max-[720px]:hidden"
          >
            {VERIFY.map((example) => (
              <TabsTrigger key={example.value} value={example.value} className={LANGUAGE_TAB}>
                {example.label}
              </TabsTrigger>
            ))}
          </TabsList>
          {VERIFY.map((example) => (
            <TabsContent key={example.value} value={example.value} className="flex">
              <Code source={example.code} />
            </TabsContent>
          ))}
        </Tabs>
      </TabsContent>
      <TabsContent value="curl" className="flex">
        <Code source={CURL} />
      </TabsContent>
      <div className="panel-foot">
        evt_01JF8Q2K9X
        <span className="hide-sm">· impact.detected · 200 · 142 ms</span>
        <Badge variant="emerald" className="ml-auto">
          DELIVERED
        </Badge>
      </div>
    </Tabs>
  );
}
