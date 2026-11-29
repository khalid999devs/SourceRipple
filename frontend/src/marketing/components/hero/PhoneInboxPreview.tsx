import { Menu, PlusCircle, Search } from 'lucide-react';
import { BrandIcon } from '@/components/shared/BrandIcon';

export function PhoneInboxPreview() {
  return (
    <div className="flex h-[844px] w-[390px] flex-col select-none bg-[#0e1117] text-[13px] text-[#e8ebf1] antialiased">
      {/* Phone Header */}
      <header className="flex h-14 items-center justify-between border-b border-[#1e2330] px-4">
        <div className="flex items-center gap-2">
          <BrandIcon size={22} />
          <strong className="text-sm font-semibold text-[#e8ebf1]">SourceRipple</strong>
        </div>
        <div className="flex items-center gap-3 text-[#8a92a4]">
          <Search className="size-4" />
          <Menu className="size-4" />
        </div>
      </header>

      {/* Main Content */}
      <div className="flex flex-1 flex-col p-4 overflow-hidden">
        <div className="mb-3">
          <h1 className="text-xl font-semibold text-[#e8ebf1]">Impact Inbox</h1>
          <p className="text-xs text-[#8a92a4]">3 open · 2 new</p>
        </div>

        {/* Filter Pills */}
        <div className="mb-3 flex gap-2 overflow-x-auto pb-1 text-xs no-scrollbar">
          <span className="flex shrink-0 items-center gap-1.5 rounded-full border border-[#2b3242] bg-[#141821] px-3 py-1 text-[#8a92a4]">
            <PlusCircle className="size-3.5" /> Project
          </span>
          <span className="flex shrink-0 items-center gap-1.5 rounded-full border border-[#f2b54a]/40 bg-[#f2b54a]/10 px-3 py-1 font-medium text-[#e8ebf1]">
            Status: <strong className="text-[#f2b54a]">NEW</strong>
          </span>
          <span className="flex shrink-0 items-center gap-1.5 rounded-full border border-[#2b3242] bg-[#141821] px-3 py-1 text-[#8a92a4]">
            <PlusCircle className="size-3.5" /> Confidence
          </span>
          <span className="flex shrink-0 items-center gap-1.5 rounded-full border border-[#2b3242] bg-[#141821] px-3 py-1 text-[#8a92a4]">
            <PlusCircle className="size-3.5" /> Source
          </span>
        </div>

        {/* Impact Cards */}
        <div className="flex flex-col gap-2.5 overflow-hidden">
          {/* Card 1 */}
          <div className="flex flex-col gap-1 rounded-xl border border-[#1e2330] bg-[#141821] p-3.5">
            <div className="flex items-center justify-between">
              <span className="rounded bg-[#f2b54a]/15 px-2 py-0.5 font-mono text-[11px] font-semibold text-[#f2b54a]">
                NEW
              </span>
              <span className="font-mono text-xs text-[#78819a]">2h ago</span>
            </div>
            <div className="font-medium text-[#e8ebf1]">
              E-commerce <span className="font-mono text-xs text-[#8a92a4]">· payment-service</span>
            </div>
            <div className="text-xs text-[#8a92a4]">
              Payments API docs › <span className="font-mono text-[#e8ebf1]">payments/parameters</span>
            </div>
            <div className="mt-1 font-mono text-xs">
              <span className="text-[#f0667c]">customer_id</span> →{' '}
              <span className="text-[#3ccf8e]">customer_reference</span>
            </div>
          </div>

          {/* Card 2 */}
          <div className="flex flex-col gap-1 rounded-xl border border-[#1e2330] bg-[#141821] p-3.5">
            <div className="flex items-center justify-between">
              <span className="rounded bg-[#f2b54a]/15 px-2 py-0.5 font-mono text-[11px] font-semibold text-[#f2b54a]">
                NEW
              </span>
              <span className="font-mono text-xs text-[#78819a]">2h ago</span>
            </div>
            <div className="font-medium text-[#e8ebf1]">
              Mobile Checkout <span className="font-mono text-xs text-[#8a92a4]">· checkout-module</span>
            </div>
            <div className="text-xs text-[#8a92a4]">
              Payments API docs › <span className="font-mono text-[#e8ebf1]">payments/parameters</span>
            </div>
            <div className="mt-1 font-mono text-xs">
              <span className="text-[#f0667c]">customer_id</span> →{' '}
              <span className="text-[#3ccf8e]">customer_reference</span>
            </div>
          </div>

          {/* Card 3 */}
          <div className="flex flex-col gap-1 rounded-xl border border-[#1e2330] bg-[#141821] p-3.5">
            <div className="flex items-center justify-between">
              <span className="rounded bg-[#5cb6f0]/15 px-2 py-0.5 font-mono text-[11px] font-semibold text-[#5cb6f0]">
                INVESTIGATING
              </span>
              <span className="font-mono text-xs text-[#78819a]">4d ago</span>
            </div>
            <div className="font-medium text-[#e8ebf1]">
              Fitness App <span className="font-mono text-xs text-[#8a92a4]">· api-throttle</span>
            </div>
            <div className="text-xs text-[#8a92a4]">
              Nutrition API docs › <span className="font-mono text-[#e8ebf1]">nutrition/rate-limits</span>
            </div>
            <div className="mt-1 font-mono text-xs text-[#8a92a4]">
              &quot;Free plan: 60 requests per minute&quot;
            </div>
          </div>

          {/* Card 4 */}
          <div className="flex flex-col gap-1 rounded-xl border border-[#1e2330] bg-[#141821] p-3.5">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-1.5">
                <span className="rounded bg-[#3ccf8e]/15 px-2 py-0.5 font-mono text-[11px] font-semibold text-[#3ccf8e]">
                  RESOLVED
                </span>
                <span className="rounded border border-dashed border-[#f39248] px-1.5 py-0.2 font-mono text-[10px] text-[#f39248]">
                  UNCERTAIN
                </span>
              </div>
              <span className="font-mono text-xs text-[#78819a]">9d ago</span>
            </div>
            <div className="font-medium text-[#e8ebf1]">
              Fitness App <span className="font-mono text-xs text-[#8a92a4]">· meal-sync</span>
            </div>
            <div className="text-xs text-[#8a92a4]">
              Nutrition API docs › <span className="font-mono text-[#e8ebf1]">nutrition/endpoints</span>
            </div>
            <div className="mt-1 font-mono text-xs text-[#8a92a4]">
              Section moved: &quot;Endpoints&quot; → &quot;Food endpoints&quot;
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
