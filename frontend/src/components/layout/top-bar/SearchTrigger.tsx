import { Search } from 'lucide-react';

import { useUiStore } from '@/stores/ui-store';

export function SearchTrigger() {
  const setCommandPaletteOpen = useUiStore((state) => state.setCommandPaletteOpen);

  return (
    <button
      type="button"
      aria-label="Search"
      onClick={() => setCommandPaletteOpen(true)}
      className="flex size-9 items-center justify-center gap-2 rounded-md transition-colors duration-150 hover:text-foreground min-[721px]:w-full min-[721px]:max-w-xs min-[721px]:justify-start min-[721px]:border min-[721px]:bg-surface-1 min-[721px]:px-3 min-[721px]:text-sm min-[721px]:text-muted-foreground"
    >
      <Search aria-hidden className="size-5 shrink-0 min-[721px]:size-4" />
      <span className="hidden truncate min-[721px]:inline">Search…</span>
      <kbd className="ml-auto hidden rounded border bg-surface-2 px-1.5 font-mono text-xs min-[721px]:inline">
        ⌘K
      </kbd>
    </button>
  );
}
