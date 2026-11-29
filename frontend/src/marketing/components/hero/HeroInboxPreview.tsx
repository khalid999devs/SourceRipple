import {
  Bell,
  Check,
  ChevronDown,
  ChevronUp,
  FolderKanban,
  GitCompareArrows,
  Globe,
  Inbox,
  LayoutDashboard,
  Plus,
  PlusCircle,
  Search,
  Settings,
  Shield,
  Waypoints,
  Webhook,
  X,
} from 'lucide-react';
import { BrandIcon } from '@/components/shared/BrandIcon';

export function HeroInboxPreview() {
  return (
    <div className="flex h-[900px] w-[1440px] select-none text-[13px] text-[#e8ebf1] antialiased">
      {/* Sidebar */}
      <aside className="flex w-[240px] flex-col border-r border-[#1e2330] bg-[#080a0f] p-3">
        <div className="mb-3 flex h-11 items-center gap-2.5 rounded-lg border border-[#2b3242] bg-[#141821] px-2.5">
          <BrandIcon size={20} />
          <span className="font-medium text-[#e8ebf1]">Demo Org</span>
          <ChevronDown className="ml-auto size-4 text-[#78819a]" />
        </div>

        <div className="flex flex-1 flex-col gap-1">
          <div className="px-2 pt-2 pb-1 text-[11px] font-medium tracking-wider text-[#78819a] uppercase">
            Workspace
          </div>
          <div className="flex items-center gap-2.5 rounded-md px-2.5 py-1.5 text-[#8a92a4]">
            <LayoutDashboard className="size-4" />
            <span>Overview</span>
          </div>
          <div className="flex items-center gap-2.5 rounded-md px-2.5 py-1.5 text-[#8a92a4]">
            <FolderKanban className="size-4" />
            <span>Projects</span>
          </div>
          <div className="flex items-center gap-2.5 rounded-md px-2.5 py-1.5 text-[#8a92a4]">
            <Globe className="size-4" />
            <span>Sources</span>
          </div>
          <div className="flex items-center gap-2.5 rounded-md px-2.5 py-1.5 text-[#8a92a4]">
            <GitCompareArrows className="size-4" />
            <span>Changes</span>
          </div>
          <div className="flex items-center gap-2.5 rounded-md px-2.5 py-1.5 text-[#8a92a4]">
            <Waypoints className="size-4" />
            <span>Dependency Map</span>
          </div>
          <div className="flex items-center gap-2.5 rounded-md bg-[#2dcbe3]/10 px-2.5 py-1.5 font-medium text-[#2dcbe3]">
            <Inbox className="size-4" />
            <span>Impact Inbox</span>
            <span className="ml-auto rounded-full bg-[#f2b54a] px-1.5 py-0.2 text-[11px] font-semibold text-[#080a0f]">
              2
            </span>
          </div>
          <div className="flex items-center gap-2.5 rounded-md px-2.5 py-1.5 text-[#8a92a4]">
            <Webhook className="size-4" />
            <span>Integrations</span>
          </div>

          <div className="px-2 pt-4 pb-1 text-[11px] font-medium tracking-wider text-[#78819a] uppercase">
            Admin
          </div>
          <div className="flex items-center gap-2.5 rounded-md px-2.5 py-1.5 text-[#8a92a4]">
            <Shield className="size-4" />
            <span>Admin</span>
          </div>
        </div>

        <div className="mt-auto flex flex-col gap-1 border-t border-[#1e2330] pt-2">
          <div className="flex items-center gap-2.5 rounded-md px-2.5 py-1.5 text-[#8a92a4]">
            <Bell className="size-4" />
            <span>Notifications</span>
          </div>
          <div className="flex items-center gap-2.5 rounded-md px-2.5 py-1.5 text-[#8a92a4]">
            <Settings className="size-4" />
            <span>Settings</span>
          </div>
          <div className="mt-2 flex items-center gap-2 rounded-lg border border-[#1e2330] bg-[#0e1117] p-2">
            <span className="flex size-7 items-center justify-center rounded-md bg-[#1b202b] text-xs font-semibold text-[#2dcbe3]">
              KH
            </span>
            <div className="flex flex-col">
              <span className="font-medium text-[#e8ebf1]">Khalid</span>
              <span className="text-[11px] text-[#78819a]">MAINTAINER · ADMIN</span>
            </div>
          </div>
        </div>
      </aside>

      {/* Main Area */}
      <div className="flex flex-1 flex-col bg-[#0e1117]">
        {/* Top bar */}
        <header className="flex h-14 items-center justify-between border-b border-[#1e2330] px-6">
          <div className="flex items-center gap-2 text-sm text-[#8a92a4]">
            <span className="font-medium text-[#e8ebf1]">All projects</span>
            <ChevronDown className="size-4 text-[#78819a]" />
          </div>

          <div className="flex h-9 w-80 items-center gap-2 rounded-md border border-[#1e2330] bg-[#141821] px-3 text-[#78819a]">
            <Search className="size-4" />
            <span>Search or jump to...</span>
            <kbd className="ml-auto rounded border border-[#2b3242] px-1.5 py-0.5 text-[10px] text-[#8a92a4]">
              ⌘K
            </kbd>
          </div>

          <button
            type="button"
            className="flex h-8 items-center gap-1.5 rounded-md border border-[#2b3242] bg-[#141821] px-3 font-medium text-[#e8ebf1]"
          >
            <Plus className="size-4" />
            <span>New watch</span>
          </button>
        </header>

        {/* Content & Docked Sheet */}
        <div className="relative flex flex-1 overflow-hidden">
          <div className="flex-1 p-6 pr-[620px]">
            <div className="mb-5">
              <h1 className="text-2xl font-semibold tracking-tight text-[#e8ebf1]">
                Impact Inbox
              </h1>
              <p className="mt-0.5 text-xs text-[#8a92a4]">3 open · 2 new</p>
            </div>

            <div className="mb-4 flex flex-wrap gap-2 text-xs">
              <span className="flex items-center gap-1.5 rounded-full border border-[#2b3242] bg-[#141821] px-3 py-1 text-[#8a92a4]">
                <PlusCircle className="size-3.5" /> Project
              </span>
              <span className="flex items-center gap-1.5 rounded-full border border-[#f2b54a]/40 bg-[#f2b54a]/10 px-3 py-1 font-medium text-[#e8ebf1]">
                Status: <strong className="text-[#f2b54a]">NEW</strong>
              </span>
              <span className="flex items-center gap-1.5 rounded-full border border-[#2b3242] bg-[#141821] px-3 py-1 text-[#8a92a4]">
                <PlusCircle className="size-3.5" /> Confidence
              </span>
              <span className="flex items-center gap-1.5 rounded-full border border-[#2b3242] bg-[#141821] px-3 py-1 text-[#8a92a4]">
                <PlusCircle className="size-3.5" /> Source
              </span>
              <span className="flex items-center gap-1.5 rounded-full border border-[#2b3242] bg-[#141821] px-3 py-1 text-[#8a92a4]">
                <PlusCircle className="size-3.5" /> Date
              </span>
            </div>

            <div className="overflow-hidden rounded-xl border border-[#1e2330] bg-[#141821]">
              {/* Item 1 */}
              <div className="flex flex-col gap-1 border-b border-[#1e2330] p-3.5">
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

              {/* Item 2 - Selected */}
              <div className="flex flex-col gap-1 bg-[#2dcbe3]/10 p-3.5 shadow-[inset_2px_0_0_#2dcbe3]">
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
            </div>

            <div className="mt-4 flex items-center justify-between text-xs text-[#8a92a4]">
              <span>
                <strong className="font-mono text-[#e8ebf1]">2</strong> of{' '}
                <strong className="font-mono text-[#e8ebf1]">11</strong> impacts · 9 hidden by filter
              </span>
              <span className="cursor-pointer text-[#2dcbe3]">Clear filters</span>
            </div>
          </div>

          {/* Right Detail Sheet */}
          <aside className="absolute top-0 right-0 bottom-0 flex w-[600px] flex-col border-l border-[#1e2330] bg-[#141821] p-6 shadow-[-16px_0_32px_rgba(0,0,0,0.3)]">
            <div className="border-b border-[#1e2330] pb-4">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <span className="rounded bg-[#f2b54a]/15 px-2 py-0.5 font-mono text-[11px] font-semibold text-[#f2b54a]">
                    NEW
                  </span>
                  <span className="font-medium text-[#e8ebf1]">
                    Mobile Checkout <span className="font-mono text-xs text-[#8a92a4]">· checkout-module</span>
                  </span>
                </div>
                <div className="flex items-center gap-1 text-[#8a92a4]">
                  <ChevronUp className="size-4" />
                  <ChevronDown className="size-4" />
                  <X className="size-4 ml-2 text-[#78819a]" />
                </div>
              </div>
              <p className="mt-1 text-xs text-[#8a92a4]">
                Payments API docs › <span className="font-mono text-[#e8ebf1]">payments/parameters</span> · detected 2h ago
              </p>
            </div>

            <div className="mt-4 flex flex-1 flex-col gap-5 overflow-hidden">
              <div>
                <span className="text-xs font-semibold tracking-wider text-[#78819a] uppercase">
                  Why flagged
                </span>
                <div className="mt-1 flex items-center gap-2 rounded-md border border-[#1e2330] bg-[#0e1117] px-3 py-2 font-mono text-xs text-[#e8ebf1]">
                  <span>checkout-module</span>
                  <span className="text-[#2dcbe3]">→</span>
                  <span>payments/parameters</span>
                  <span className="text-[#2dcbe3]">→</span>
                  <span className="text-[#78819a]">chg_7Hk2pQ</span>
                </div>
                <p className="mt-1 text-xs text-[#8a92a4]">
                  The section this dependency is pinned to was modified.
                </p>
              </div>

              <div>
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold tracking-wider text-[#78819a] uppercase">
                    Evidence
                  </span>
                  <span className="text-xs text-[#2dcbe3]">Open change ↗</span>
                </div>
                <div className="mt-1.5 overflow-hidden rounded-lg border border-[#1e2330] bg-[#080a0f]">
                  <div className="flex items-center justify-between border-b border-[#1e2330] bg-[#0e1117] px-3 py-1.5 font-mono text-[11px] text-[#8a92a4]">
                    <span>payments/parameters</span>
                    <span>v11 → v12</span>
                  </div>
                  <div className="p-3 font-mono text-xs leading-relaxed">
                    <div className="text-[#8a92a4]">
                      <span className="inline-block w-4 text-[#78819a]">2</span>
                      Send these fields in the JSON body of POST /v1/payments.
                    </div>
                    <div className="bg-[#f0667c]/15 text-[#f0667c]">
                      <span className="inline-block w-4 text-[#78819a]">3</span>
                      − <del>customer_id</del> · string · required
                    </div>
                    <div className="bg-[#3ccf8e]/15 text-[#3ccf8e]">
                      <span className="inline-block w-4 text-[#78819a]">3</span>
                      + <ins>customer_reference</ins> · string · required
                    </div>
                    <div className="text-[#8a92a4]">
                      <span className="inline-block w-4 text-[#78819a]">4</span>
                      amount · integer · required
                    </div>
                  </div>
                </div>
              </div>

              <div className="flex gap-2">
                <button
                  type="button"
                  className="flex-1 rounded-md bg-[#2dcbe3] py-2 font-medium text-[#031318]"
                >
                  <Check className="mr-1.5 inline size-4" />
                  Mark reviewed
                </button>
                <button
                  type="button"
                  className="rounded-md border border-[#2b3242] bg-[#141821] px-4 py-2 font-medium text-[#e8ebf1]"
                >
                  Dismiss
                </button>
              </div>

              <div>
                <span className="text-xs font-semibold tracking-wider text-[#78819a] uppercase">
                  History
                </span>
                <div className="mt-2 flex flex-col gap-2 border-l border-[#1e2330] pl-3 text-xs text-[#8a92a4]">
                  <div>Notified 4 members of Demo Org · 2h ago</div>
                  <div>Impact created as NEW · 2h ago</div>
                  <div>Change detected · Check now by Khalid · 2h ago</div>
                </div>
              </div>
            </div>
          </aside>
        </div>
      </div>
    </div>
  );
}
