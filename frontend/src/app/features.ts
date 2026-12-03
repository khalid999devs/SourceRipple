/**
 * Built features that are hidden from the interface. The code and the API behind each one stay in
 * place; set a flag to true to show it again.
 */
const flags = {
  /** Project API keys, the MCP tab and every mention of MCP on the landing page. */
  apiKeysAndMcp: false,
  /** The "Send test" webhook button. */
  webhookTestPing: false,
  /** The Failing sources and Stats tabs in the admin console. */
  adminFailingSourcesAndStats: false,
  /** The privacy and terms pages and every link to them. */
  legalPages: false,
  /** Creating and switching organizations; a new maintainer gets one workspace automatically. */
  multipleOrganizations: false,
};

export const features: Readonly<Record<keyof typeof flags, boolean>> = flags;
