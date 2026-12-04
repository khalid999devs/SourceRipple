import { create } from 'zustand';
import { createJSONStorage, persist } from 'zustand/middleware';

export type DiffViewMode = 'split' | 'unified';

/** "system" follows the operating system's light or dark setting. */
export type ThemePreference = 'light' | 'dark' | 'system';

export interface InboxFilters {
  projectId?: string;
  status?: string;
  confidence?: string;
  sourceId?: string;
  date?: string;
}

interface PreferencesState {
  theme: ThemePreference;
  sidebarCollapsed: boolean;
  activeOrganizationId: string | null;
  activeProjectId: string | null;
  diffViewMode: DiffViewMode;
  inboxFilters: InboxFilters;
  setTheme: (theme: ThemePreference) => void;
  toggleSidebar: () => void;
  setActiveOrganization: (organizationId: string | null) => void;
  setActiveProject: (projectId: string | null) => void;
  setDiffViewMode: (mode: DiffViewMode) => void;
  setInboxFilters: (filters: InboxFilters) => void;
}

export const usePreferencesStore = create<PreferencesState>()(
  persist(
    (set) => ({
      theme: 'dark',
      sidebarCollapsed: false,
      activeOrganizationId: null,
      activeProjectId: null,
      diffViewMode: 'split',
      inboxFilters: {},
      setTheme: (theme) => set({ theme }),
      toggleSidebar: () => set((state) => ({ sidebarCollapsed: !state.sidebarCollapsed })),
      setActiveOrganization: (activeOrganizationId) =>
        set({ activeOrganizationId, activeProjectId: null }),
      setActiveProject: (activeProjectId) => set({ activeProjectId }),
      setDiffViewMode: (diffViewMode) => set({ diffViewMode }),
      setInboxFilters: (inboxFilters) => set({ inboxFilters }),
    }),
    {
      name: 'sourceripple.preferences',
      version: 1,
      storage: createJSONStorage(() => localStorage),
    },
  ),
);
