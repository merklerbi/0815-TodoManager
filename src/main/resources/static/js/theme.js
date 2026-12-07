(() => {
  const key = 'todomanager.theme';
  const root = document.documentElement;
  const themes = new Set(['system', 'light', 'dark']);
  let preference = 'system';

  try {
    const stored = localStorage.getItem(key);
    if (themes.has(stored)) preference = stored;
  } catch {
    // The system theme still works when storage is unavailable.
  }

  function applyTheme() {
    if (preference === 'system') delete root.dataset.theme;
    else root.dataset.theme = preference;
  }

  function syncControls() {
    for (const control of document.querySelectorAll('[data-theme-picker]')) {
      control.value = preference;
    }
  }

  applyTheme();
  root.classList.add('enhanced');
  document.addEventListener('DOMContentLoaded', syncControls);
  document.addEventListener('htmx:afterSettle', syncControls);
  document.addEventListener('htmx:historyRestore', syncControls);
  document.addEventListener('change', ({target}) => {
    if (!target.matches('[data-theme-picker]') || !themes.has(target.value)) return;
    preference = target.value;
    applyTheme();
    syncControls();
    try {
      localStorage.setItem(key, preference);
    } catch {
      // The selected theme remains active for this page.
    }
  });
})();
