import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/overlay/dialog';
import { useUiStore } from '@/stores/ui-store';

const GROUPS = [
  {
    title: 'Anywhere',
    keys: [
      ['⌘ K', 'Open the command palette (Ctrl K on Windows and Linux)'],
      ['g o', 'Go to Overview'],
      ['g p', 'Go to Projects'],
      ['g i', 'Go to Impact Inbox'],
      ['n', 'New watch'],
      ['?', 'Show this sheet'],
    ],
  },
  {
    title: 'Impact Inbox',
    keys: [
      ['j / k', 'Next or previous impact'],
      ['e', 'Mark investigating'],
      ['r', 'Resolve'],
      ['d', 'Dismiss (asks for a note)'],
      ['Esc', 'Close the detail panel'],
    ],
  },
] as const;

export function ShortcutSheet() {
  const open = useUiStore((state) => state.shortcutSheetOpen);
  const setOpen = useUiStore((state) => state.setShortcutSheetOpen);

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Keyboard shortcuts</DialogTitle>
          <DialogDescription>Shortcuts are off while you type in a field.</DialogDescription>
        </DialogHeader>
        {GROUPS.map((group) => (
          <section key={group.title} className="grid gap-2">
            <h3 className="text-xs text-subtle">{group.title}</h3>
            <dl className="grid grid-cols-[88px_1fr] gap-x-3 gap-y-2 text-[13px]">
              {group.keys.map(([keys, action]) => (
                <div key={keys} className="contents">
                  <dt>
                    <kbd className="rounded border bg-surface-2 px-1.5 py-0.5 font-mono text-[11px]">
                      {keys}
                    </kbd>
                  </dt>
                  <dd className="text-muted-foreground">{action}</dd>
                </div>
              ))}
            </dl>
          </section>
        ))}
      </DialogContent>
    </Dialog>
  );
}
