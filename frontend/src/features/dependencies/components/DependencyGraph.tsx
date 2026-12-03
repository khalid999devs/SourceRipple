import '@xyflow/react/dist/style.css';
import './dependency-graph.css';

import {
  Background,
  Controls,
  type Edge,
  type Node,
  Position,
  ReactFlow,
  ReactFlowProvider,
} from '@xyflow/react';
import { useMemo } from 'react';
import { useNavigate } from 'react-router';

import type { Impact } from '@/features/impacts/api';
import type { components } from '@/lib/api/schema';

import type { Dependency } from '../api';

type Watch = components['schemas']['WatchResponse'];
type Project = components['schemas']['ProjectResponse'];

const COLUMN = 280;
const ROW = 56;
const NODE_WIDTH = 220;

type Tone = 'new' | 'investigating' | 'idle';

const TONE_CLASS: Record<Tone, string> = {
  new: 'border-amber/60 [&_i]:bg-amber',
  investigating: 'border-sky/60 [&_i]:bg-sky',
  idle: '[&_i]:bg-subtle',
};

interface Props {
  items: Dependency[];
  watches: Watch[];
  projects: Project[];
  openImpacts: Impact[];
  onSelect: (dependency: Dependency) => void;
}

function label(text: string, tone?: Tone, caption?: string) {
  return (
    <span className="flex min-w-0 items-center gap-2 text-left">
      {tone && <i aria-hidden className="size-2 shrink-0 rounded-full" />}
      <span className="min-w-0">
        <span className="block truncate text-[12px] text-foreground">{text}</span>
        {caption && <span className="block truncate text-[11px] text-subtle">{caption}</span>}
      </span>
    </span>
  );
}

function shortUrl(url: string | undefined) {
  try {
    return url ? new URL(url).host + new URL(url).pathname.replace(/\/$/, '') : '';
  } catch {
    return url ?? '';
  }
}

function toneFor(impacts: Impact[]): Tone {
  if (impacts.some((impact) => impact.reviewStatus === 'NEW')) return 'new';
  if (impacts.some((impact) => impact.reviewStatus === 'INVESTIGATING')) return 'investigating';
  return 'idle';
}

/** Source → Section → Dependency → Project, one column each, in the order rows first appear. */
function buildGraph({ items, watches, projects, openImpacts }: Omit<Props, 'onSelect'>) {
  const watchById = new Map(watches.map((watch) => [watch.watchId, watch]));
  const projectById = new Map(projects.map((project) => [project.id, project]));
  const impactsByDependency = new Map<string, Impact[]>();
  for (const impact of openImpacts) {
    if (!impact.dependencyId) continue;
    impactsByDependency.set(impact.dependencyId, [
      ...(impactsByDependency.get(impact.dependencyId) ?? []),
      impact,
    ]);
  }

  const columns: string[][] = [[], [], [], []];
  const nodes = new Map<string, Node>();
  const edges = new Map<string, Edge>();

  function add(column: number, id: string, node: Omit<Node, 'id' | 'position'>) {
    if (nodes.has(id)) return;
    columns[column]!.push(id);
    nodes.set(id, { id, position: { x: 0, y: 0 }, ...node });
  }

  function link(from: string, to: string, live: boolean) {
    const id = `${from}->${to}`;
    const existing = edges.get(id);
    edges.set(id, {
      id,
      source: from,
      target: to,
      animated: live || Boolean(existing?.animated),
      style: { stroke: live || existing?.animated ? 'var(--amber)' : 'var(--border-strong)' },
    });
  }

  const base = {
    sourcePosition: Position.Right,
    targetPosition: Position.Left,
    style: { width: NODE_WIDTH },
  };

  for (const item of items) {
    const watch = watchById.get(item.watchId);
    const project = projectById.get(item.projectId);
    const impacts = impactsByDependency.get(item.dependencyId ?? '') ?? [];
    const tone = toneFor(impacts);
    const live = tone !== 'idle';
    // Watches from different projects can share one source; keying by it shows the fan-out.
    const sourceKey = watch?.sourceId ?? item.watchId;
    const sourceId = `source:${sourceKey}`;
    const sectionId = `section:${sourceKey}:${item.sectionKey ?? '*'}`;
    const dependencyId = `dependency:${item.dependencyId}`;
    const projectId = `project:${item.projectId}`;

    add(0, sourceId, {
      ...base,
      type: 'input',
      data: { label: label(watch?.name || shortUrl(watch?.canonicalUrl) || 'Source') },
    });
    add(1, sectionId, {
      ...base,
      data: { label: label(item.sectionKey ?? 'Whole page') },
    });
    add(2, dependencyId, {
      ...base,
      className: `is-link ${TONE_CLASS[tone]}`,
      data: {
        label: label(
          item.displayName ?? item.externalId ?? 'Dependency',
          tone,
          impacts.length ? `${impacts.length} open` : item.externalId,
        ),
        dependency: item,
      },
    });
    add(3, projectId, {
      ...base,
      type: 'output',
      className: 'is-link',
      data: { label: label(project?.name ?? 'Project') },
    });
    link(sourceId, sectionId, live);
    link(sectionId, dependencyId, live);
    link(dependencyId, projectId, live);
  }

  const tallest = Math.max(...columns.map((column) => column.length));
  columns.forEach((column, x) => {
    const offset = ((tallest - column.length) * ROW) / 2;
    column.forEach((id, y) => {
      nodes.get(id)!.position = { x: x * COLUMN, y: offset + y * ROW };
    });
  });

  return { nodes: [...nodes.values()], edges: [...edges.values()], height: tallest * ROW };
}

export default function DependencyGraph({ onSelect, ...data }: Props) {
  const navigate = useNavigate();
  const graph = useMemo(() => buildGraph(data), [data]);

  return (
    <div
      className="dependency-graph rounded-xl border bg-card"
      style={{ height: Math.min(Math.max(graph.height + 120, 360), 720) }}
    >
      <ReactFlowProvider>
        <ReactFlow
          nodes={graph.nodes}
          edges={graph.edges}
          fitView
          minZoom={0.3}
          nodesDraggable={false}
          nodesConnectable={false}
          onNodeClick={(_, node) => {
            const dependency = (node.data as { dependency?: Dependency }).dependency;
            if (dependency) onSelect(dependency);
            else if (node.id.startsWith('project:'))
              navigate(`/app/impacts?project=${node.id.slice('project:'.length)}`);
          }}
        >
          <Background gap={24} size={1} color="var(--border)" />
          <Controls showInteractive={false} position="bottom-right" />
        </ReactFlow>
      </ReactFlowProvider>
    </div>
  );
}
