// Applies a saved light theme before the first paint, so app pages never flash dark.
// It sits in /assets because the backend already serves that folder publicly. Assets are cached
// for a year, so give the file a new version in its name whenever it changes.
(function () {
  try {
    if (!/^\/(app|login|register)(\/|$)/.test(location.pathname)) return;
    var saved = JSON.parse(localStorage.getItem('sourceripple.preferences') || '{}');
    var theme = saved.state && saved.state.theme;
    var light =
      theme === 'light' ||
      (theme === 'system' && window.matchMedia('(prefers-color-scheme: light)').matches);
    if (!light) return;
    var root = document.documentElement;
    root.classList.remove('dark');
    root.classList.add('light');
    document.querySelector('meta[name="color-scheme"]').setAttribute('content', 'light');
    document.querySelector('meta[name="theme-color"]').setAttribute('content', '#f7f7f8');
  } catch (error) {
    // Keep the dark default when storage is blocked or the saved value is unreadable.
  }
})();
