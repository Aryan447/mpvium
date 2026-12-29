export interface SiteTranslations {
  meta: {
    title: string;
    description: string;
    featuresTitle: string;
    featuresDescription: string;
    doctrineTitle: string;
    doctrineDescription: string;
    screenshotsTitle: string;
    screenshotsDescription: string;
    changelogTitle: string;
    changelogDescription: string;
    downloadTitle: string;
    downloadDescription: string;
    supportTitle: string;
    supportDescription: string;
    privacyTitle?: string;
    privacyDescription?: string;
    notFoundTitle: string;
    notFoundDescription: string;
  };
  nav: {
    features: string;
    doctrine: string;
    screenshots: string;
    changelog: string;
    download: string;
    support: string;
    openMenu: string;
    closeMenu: string;
    languageLabel: string;
  };
  hero: {
    badge: string;
    tagline: string;
    subtitle: string;
    downloadStable: string;
    getViaPlayStore?: string;
    playStoreBadge?: string;
    githubBadge?: string;
    checkingPreview: string;
    resolvingVersions: string;
    downloadStableTag: string;
    downloadPreviewTag: string;
    noPreview: string;
    latestMeta: string;
    releasesUnavailable: string;
    logoAlt: string;
    screenshotAlt: string;
  };
  why: {
    heading: string;
    introPrefix: string;
    introHighlight: string;
    introSuffix: string;
    col1Eyebrow: string;
    col1Title: string;
    col1Body: string;
    col1Bullets: [string, string, string];
    col2Eyebrow: string;
    col2Title: string;
    col2Body: string;
    col2Bullets: [string, string, string, string];
    col3Eyebrow: string;
    col3Title: string;
    col3Body: string;
    col3Bullets: [string, string, string];
    engineHeading: string;
    engineCompare: string;
    engineBody: string;
    engineBenefits: Array<{ title: string; description: string }>;
  };
  home: {
    featuresHeading: string;
    featuresSubtitle: string;
    exploreFeatures: string;
    shotsHeading: string;
    shotsSubtitle: string;
    viewGallery: string;
    themesHeading: string;
    themesSubtitle: string;
    ctaHeading: string;
    ctaBody: string;
    ctaGet: string;
    ctaDiscord: string;
    ctaTelegram: string;
    ctaReddit: string;
  };
  featuresPage: {
    heading: string;
    subtitle: string;
    andMore: string;
    items: Array<{ title: string; description: string }>;
    moreItems: string[];
  };
  screenshotsPage: {
    heading: string;
    subtitle: string;
    morePrefix: string;
    moreLink: string;
    moreSuffix: string;
    shots: Array<{ alt: string; title: string; caption: string }>;
  };
  downloadPage: {
    heading: string;
    subtitle: string;
    tableHeading: string;
    colApk: string;
    colDevices: string;
    apks: Array<{ file: string; devices: string }>;
    footerPrefix: string;
    footerRelease: string;
    footerMiddle: string;
    footerReadme: string;
    footerSuffix: string;
    downloadChannels?: {
      playStore: {
        badge: string;
        heading: string;
        recommendation: string;
        description: string;
        action: string;
      };
      github: {
        badge: string;
        heading: string;
        recommendation: string;
        description: string;
        action: string;
      };
    };
    playTesting?: {
      badge: string;
      heading: string;
      subtitle: string;
      steps: Array<{
        title: string;
        action: string;
      }>;
      note: string;
    };
  };
  doctrinePage: {
    generatedFrom: string;
    readFile: string;
    linkTo: string;
  };
  changelogPage: {
    heading: string;
    subtitlePrefix: string;
    subtitleLink: string;
    subtitleSuffix: string;
    empty: string;
  };
  supportPage: {
    heading: string;
    body: string;
    coffeeTitle: string;
    coffeeDescription: string;
    coffeeButton: string;
    starTitle: string;
    starDescription: string;
    starButton: string;
    note: string;
  };
  privacyPage?: {
    heading: string;
    intro: string;
    lastUpdated: string;
    sections: Array<{
      title: string;
      paragraphs: string[];
      bullets?: string[];
    }>;
  };
  notFoundPage: {
    title: string;
    body: string;
    backHome: string;
  };
  footer: {
    releases: string;
    doctrine: string;
    support: string;
    privacy?: string;
    abiNote: string;
  };
}
