// Applies a saved dark theme before the first paint, so no page flashes light first.
// It sits in /assets because the backend already serves that folder publicly. Assets are cached
// for a year, so give the file a new version in its name whenever it changes.
(function () {
  try {
    var saved = JSON.parse(localStorage.getItem('sourceripple.preferences') || '{}');
    var theme = saved.state && saved.state.theme;
    // Same rule as the store migration. A dark saved before version 2 was only the old default.
    if (theme === 'dark' && (saved.version || 0) < 2) return;
    var dark =
      theme === 'dark' ||
      (theme === 'system' && !window.matchMedia('(prefers-color-scheme: light)').matches);
    if (!dark) return;
    var root = document.documentElement;
    root.classList.remove('light');
    root.classList.add('dark');
    document.querySelector('meta[name="color-scheme"]').setAttribute('content', 'dark');
    document.querySelector('meta[name="theme-color"]').setAttribute('content', '#08090a');
  } catch (error) {
    // Keep the light default when storage is blocked or the saved value is unreadable.
  }
})();
