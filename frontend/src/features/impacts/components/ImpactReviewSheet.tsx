import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowUpRight, ChevronDown, ChevronUp } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router';

import { features } from '@/app/features';
import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Button } from '@/components/ui/form/button';
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetFooter,
  SheetHeader,
  SheetTitle,
} from '@/components/ui/overlay/sheet';
import { changesKeys } from '@/features/changes/api';
import { projectsKeys } from '@/features/projects/api';
import { isDialogOpen, isTypingTarget } from '@/hooks/useShortcuts';

import {
  type Impact,
  impactDetail,
  impactsKeys,
  isOpenImpact,
  type ReviewImpact,
  reviewImpact,
} from '../api';

type Action = Exclude<ReviewImpact['status'], 'NEW'>;

interface Props {
  id: string;
  canReview: boolean;
  close: () => void;
  previous?: () => void;
  next?: () => void;
}

export function ImpactReviewSheet({ id, canReview, close, previous, next }: Props) {
  const result = useQuery(impactDetail(id));
  const impact = result.data;

  return (
    <Sheet
      open
      onOpenChange={(open) => {
        if (!open) close();
      }}
    >
      <SheetContent
        data-keys="passthrough"
        className="w-full gap-0 sm:max-w-lg xl:top-[52px] xl:h-[calc(100dvh-52px)] xl:w-[600px] xl:max-w-none"
        overlayClassName="xl:top-[52px] xl:bg-transparent"
      >
        {impact ? (
          <ImpactReview
            impact={impact}
            id={id}
            canReview={canReview}
            previous={previous}
            next={next}
          />
        ) : (
          <>
            <SheetHeader>
              <SheetTitle>Impact detail</SheetTitle>
              <SheetDescription>Review a dependency affected by a change.</SheetDescription>
            </SheetHeader>
            <div className="px-4">
              {result.isError ? (
                <DataState
                  kind="error"
                  title="Could not load impact"
                  detail={result.error.message}
                  onRetry={() => void result.refetch()}
                />
              ) : result.isLoading ? (
                <DataState kind="loading" />
              ) : (
                <DataState
                  kind="empty"
                  title="Impact unavailable"
                  detail="Choose another impact from the inbox."
                />
              )}
            </div>
          </>
        )}
      </SheetContent>
    </Sheet>
  );
}

function ImpactReview({
  impact,
  id,
  canReview,
  previous,
  next,
}: Omit<Props, 'close'> & { impact: Impact }) {
  const client = useQueryClient();
  const [note, setNote] = useState(impact.reviewerNote ?? '');
  const [noteError, setNoteError] = useState(false);
  const noteField = useRef<HTMLTextAreaElement>(null);
  const detailKey = impactsKeys.detail(id);
  const listKey = impactsKeys.project(impact.projectId ?? '');
  const mutation = useMutation({
    mutationFn: (request: ReviewImpact) => reviewImpact(id, request),
    meta: { errorShownInline: true },
    onMutate: async (request) => {
      await Promise.all([
        client.cancelQueries({ queryKey: detailKey }),
        client.cancelQueries({ queryKey: listKey }),
      ]);
      const previousDetail = client.getQueryData<Impact>(detailKey);
      const lists = client.getQueriesData<Impact[]>({ queryKey: listKey });
      const update = (item: Impact): Impact => ({
        ...item,
        reviewStatus: request.status,
        reviewerNote: request.note,
      });
      if (previousDetail) client.setQueryData(detailKey, update(previousDetail));
      for (const [key, items] of lists) {
        if (items)
          client.setQueryData(
            key,
            items.map((item) => (item.impactId === id ? update(item) : item)),
          );
      }
      return { previousDetail, lists };
    },
    onError: (_error, _request, context) => {
      if (context?.previousDetail) client.setQueryData(detailKey, context.previousDetail);
      for (const [key, before] of context?.lists ?? []) {
        const previousItem = before?.find((item) => item.impactId === id);
        if (previousItem)
          client.setQueryData<Impact[]>(key, (items) =>
            items?.map((item) => (item.impactId === id ? previousItem : item)),
          );
      }
    },
    onSuccess: (saved) => {
      if (saved) {
        client.setQueryData(detailKey, saved);
        setNote(saved.reviewerNote ?? '');
      }
    },
    onSettled: async () => {
      await Promise.all([
        client.invalidateQueries({ queryKey: detailKey }),
        client.invalidateQueries({ queryKey: listKey }),
        client.invalidateQueries({ queryKey: projectsKeys.summary(impact.projectId ?? '') }),
        ...(impact.changeId
          ? [client.invalidateQueries({ queryKey: changesKeys.detail(impact.changeId) })]
          : []),
      ]);
    },
  });

  function submit(status: Action) {
    const trimmed = note.trim();
    if (status === 'DISMISSED' && !trimmed) {
      setNoteError(true);
      return;
    }
    setNoteError(false);
    mutation.mutate({ status, note: trimmed || undefined });
  }

  const source = impact.canonicalUrl ?? 'Source';
  const section = impact.sectionKey ?? impact.evidence?.key ?? 'Whole page';
  const evidence = impact.evidence;
  const dependency = impact.displayName ?? impact.externalId;
  const canInvestigate = Boolean(impact.reviewStatus && impact.reviewStatus !== 'INVESTIGATING');
  const canClose = isOpenImpact(impact);

  useEffect(() => {
    if (!canReview || !features.commandPaletteAndShortcuts) return;
    function onKeyDown(event: KeyboardEvent) {
      if (event.altKey || event.ctrlKey || event.metaKey || isTypingTarget(event.target)) return;
      if (isDialogOpen() || mutation.isPending) return;
      if (event.key === 'e' && canInvestigate) submit('INVESTIGATING');
      else if (event.key === 'r' && canClose) submit('RESOLVED');
      else if (event.key === 'd' && canClose) {
        if (note.trim()) submit('DISMISSED');
        else {
          setNoteError(true);
          noteField.current?.focus();
        }
      } else return;
      event.preventDefault();
    }
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  });
  const changeUrl =
    impact.changeId &&
    '/app/changes/' + impact.changeId + (impact.projectId ? '?project=' + impact.projectId : '');

  return (
    <>
      <SheetHeader className="border-b px-5 py-[18px] pr-12">
        <div className="flex flex-wrap items-center gap-2">
          {impact.reviewStatus && <StatusBadge status={impact.reviewStatus} />}
          {impact.confidence && <StatusBadge status={impact.confidence} />}
          <SheetTitle className="break-all">
            {impact.projectName ?? 'Impact'}
            {dependency && (
              <span className="ml-1 font-mono text-sm text-muted-foreground">· {dependency}</span>
            )}
          </SheetTitle>
          <div className="ml-auto flex shrink-0">
            <Button
              size="icon"
              variant="ghost"
              aria-label="Previous impact"
              disabled={!previous || mutation.isPending}
              onClick={previous}
            >
              <ChevronUp />
            </Button>
            <Button
              size="icon"
              variant="ghost"
              aria-label="Next impact"
              disabled={!next || mutation.isPending}
              onClick={next}
            >
              <ChevronDown />
            </Button>
          </div>
        </div>
        <SheetDescription className="break-all">
          {source} › <span className="font-mono">{section}</span> · detected{' '}
          <RelativeTime at={impact.createdAt} />
        </SheetDescription>
      </SheetHeader>
      <div className="min-h-0 flex-1 space-y-5 overflow-auto p-5">
        <section className="space-y-2">
          <h3 className="text-sm font-semibold">Why flagged</h3>
          <p className="rounded-md border bg-card p-3 font-mono text-xs break-all">
            {dependency ?? 'Dependency'} → {section} → {impact.changeId ?? 'Change'}
          </p>
          <p className="text-sm text-muted-foreground">
            {impact.confidence === 'UNCERTAIN'
              ? 'The watched section may have moved or changed.'
              : impact.sectionKey
                ? 'The section this dependency is pinned to changed.'
                : 'A watched section on this source changed.'}
          </p>
        </section>
        <section className="space-y-2">
          <div className="flex items-center justify-between gap-2">
            <h3 className="text-sm font-semibold">Evidence</h3>
            {changeUrl && (
              <Button asChild size="sm" variant="ghost">
                <Link to={changeUrl}>
                  Open change <ArrowUpRight />
                </Link>
              </Button>
            )}
          </div>
          <div className="overflow-hidden rounded-md border bg-card font-mono text-xs">
            <p className="border-b p-2 break-all text-muted-foreground">{section}</p>
            {evidence?.oldText && (
              <div className="bg-rose/10 p-2 break-words whitespace-pre-wrap text-rose">
                − <del>{evidence.oldText}</del>
              </div>
            )}
            {evidence?.newText && (
              <div className="bg-emerald/10 p-2 break-words whitespace-pre-wrap text-emerald">
                + <ins className="no-underline">{evidence.newText}</ins>
              </div>
            )}
            {!evidence?.oldText && !evidence?.newText && (
              <p className="p-2 text-muted-foreground">No evidence excerpt available.</p>
            )}
          </div>
        </section>
        {canReview && (
          <label className="block space-y-2 text-sm font-medium">
            <span>Note</span>
            <textarea
              ref={noteField}
              maxLength={2000}
              rows={3}
              className="block w-full rounded-md border border-input bg-card p-2 text-sm"
              aria-invalid={noteError}
              aria-describedby="impact-note-help"
              value={note}
              placeholder="Add context for your team"
              disabled={mutation.isPending}
              onChange={(event) => {
                setNote(event.target.value);
                setNoteError(false);
              }}
            />
            <span
              id="impact-note-help"
              role={noteError ? 'alert' : undefined}
              className={'text-xs ' + (noteError ? 'text-rose' : 'text-muted-foreground')}
            >
              {noteError ? 'Add a note to dismiss this impact.' : 'Required to dismiss.'}
            </span>
          </label>
        )}
        <section className="space-y-2">
          <h3 className="text-sm font-semibold">History</h3>
          <ul className="divide-y rounded-md border bg-card text-sm">
            {impact.reviewedAt && (
              <li className="flex flex-wrap justify-between gap-2 p-2">
                <span>
                  {impact.reviewStatus} {impact.reviewerName && '· ' + impact.reviewerName}
                </span>
                <RelativeTime at={impact.reviewedAt} />
              </li>
            )}
            <li className="flex flex-wrap justify-between gap-2 p-2">
              <span>Impact created as NEW</span>
              <RelativeTime at={impact.createdAt} />
            </li>
          </ul>
        </section>
        {mutation.isError && (
          <p className="text-sm text-rose" role="alert">
            {mutation.error.message}
          </p>
        )}
      </div>
      {canReview && (
        <SheetFooter className="flex-row flex-wrap items-center gap-2 border-t">
          {canClose && (
            <Button
              variant="ghost"
              disabled={mutation.isPending}
              onClick={() => submit('DISMISSED')}
            >
              Dismiss
            </Button>
          )}
          {canInvestigate && (
            <Button
              className="ml-auto"
              variant="secondary"
              disabled={mutation.isPending}
              onClick={() => submit('INVESTIGATING')}
            >
              Investigate
            </Button>
          )}
          {canClose && (
            <Button
              className={!canInvestigate ? 'ml-auto' : ''}
              disabled={mutation.isPending}
              onClick={() => submit('RESOLVED')}
            >
              Resolve
            </Button>
          )}
        </SheetFooter>
      )}
    </>
  );
}
