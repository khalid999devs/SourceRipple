import { useEffect } from 'react';
import { useNavigate } from 'react-router';

import { features } from '@/app/features';
import { useUiStore } from '@/stores/ui-store';

const SEQUENCE_MS = 1000;

const GO_TO: Record<string, string> = {
  o: '/app',
  p: '/app/projects',
  i: '/app/impacts',
};

/** True when a key press belongs to a text field rather than to the page. */
export function isTypingTarget(target: EventTarget | null): boolean {
  return (
    target instanceof HTMLElement &&
    Boolean(
      target.closest('input, textarea, select, [contenteditable=""], [contenteditable="true"]'),
    )
  );
}

/**
 * True when an open dialog owns the keyboard. Panels marked `data-keys="passthrough"` (the Inbox review
 * sheet) let page shortcuts through.
 */
export function isDialogOpen(): boolean {
  return Boolean(
    document.querySelector('[role="dialog"][data-state="open"]:not([data-keys="passthrough"])'),
  );
}

function plainKey(event: KeyboardEvent): boolean {
  return !event.altKey && !event.ctrlKey && !event.metaKey;
}

/** App-wide keys: ⌘K / Ctrl-K, `?`, `g o`, `g p`, `g i` and `n`. */
export function useShortcuts(): void {
  const navigate = useNavigate();

  useEffect(() => {
    if (!features.commandPaletteAndShortcuts) return;
    let pendingG = 0;

    function onKeyDown(event: KeyboardEvent) {
      const ui = useUiStore.getState();
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault();
        ui.setCommandPaletteOpen(!ui.commandPaletteOpen);
        return;
      }
      if (!plainKey(event) || event.repeat || isTypingTarget(event.target) || isDialogOpen())
        return;

      const target = GO_TO[event.key];
      if (pendingG && Date.now() - pendingG < SEQUENCE_MS && target) {
        event.preventDefault();
        pendingG = 0;
        navigate(target);
        return;
      }
      pendingG = 0;

      if (event.key === 'g') {
        pendingG = Date.now();
      } else if (event.key === 'n') {
        event.preventDefault();
        navigate('/app/watches/new');
      } else if (event.key === '?') {
        event.preventDefault();
        ui.setShortcutSheetOpen(true);
      }
    }

    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [navigate]);
}
