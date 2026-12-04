import { Copy } from 'lucide-react';
import { toast } from 'sonner';

import { Button } from '@/components/ui/form/button';

export function CopyButton({ value, label = 'Copy' }: { value: string; label?: string }) {
  async function copy() {
    try {
      await navigator.clipboard.writeText(value);
      toast.success('Copied');
    } catch {
      toast.error("Couldn't copy");
    }
  }

  return (
    <Button
      type="button"
      size="icon"
      variant="ghost"
      aria-label={label}
      onClick={() => void copy()}
    >
      <Copy aria-hidden="true" />
    </Button>
  );
}
