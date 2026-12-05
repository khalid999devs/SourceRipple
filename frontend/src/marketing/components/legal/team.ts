export interface TeamMember {
  name: string;
  role: string;
  focus: string;
  github: string;
}

export const TEAM: readonly TeamMember[] = [
  {
    name: 'Khalid Ahammed',
    role: 'Team lead',
    focus: 'CI/CD, infrastructure, integrations and deployments',
    github: 'khalid999devs',
  },
  {
    name: 'Ajoy Saha',
    role: 'Backend',
    focus: 'Identity, workspaces, monitoring, diffs and impacts',
    github: 'ajoycodes',
  },
  {
    name: 'Imrul Kayes',
    role: 'Frontend',
    focus: 'Product screens, webhooks UI and the marketing site',
    github: 'kayes2207054',
  },
];
