// Header theme toggle. The inline script in layout.html has already set the
// "dark" class on <html> before the page was drawn; this file only handles clicks.
// An explicit choice is saved in localStorage; without one, the OS setting wins.
(function () {
    const root = document.documentElement;
    const button = document.getElementById('theme-toggle');
    const systemDark = window.matchMedia('(prefers-color-scheme: dark)');

    function savedTheme() {
        try {
            return localStorage.getItem('theme');
        } catch (e) {
            return null;
        }
    }

    function updateLabel() {
        const dark = root.classList.contains('dark');
        button.setAttribute('aria-label', dark ? 'Switch to light mode' : 'Switch to dark mode');
    }

    button.addEventListener('click', function () {
        const dark = !root.classList.contains('dark');
        root.classList.toggle('dark', dark);
        try {
            localStorage.setItem('theme', dark ? 'dark' : 'light');
        } catch (e) {
            // Storage blocked (private mode): the choice lasts until the page is reloaded.
        }
        // Logged-in users: also save the choice in their profile, so other devices follow it.
        if (root.dataset.loggedIn === 'true') {
            const token = document.querySelector('meta[name="_csrf"]');
            const header = document.querySelector('meta[name="_csrf_header"]');
            const headers = { 'Content-Type': 'application/json' };
            if (token && header) headers[header.content] = token.content;
            fetch('/api/settings/theme', { method: 'POST', headers: headers,
                body: JSON.stringify({ theme: dark ? 'DARK' : 'LIGHT' }) }).catch(function () {});
        }
        updateLabel();
    });

    // Follow OS changes live, but only while the user has not picked a theme.
    systemDark.addEventListener('change', function (event) {
        if (!savedTheme()) {
            root.classList.toggle('dark', event.matches);
            updateLabel();
        }
    });

    // After login or saving Settings, the server tells us the theme stored in the user's profile
    // (data-sync-theme on <html>); copy it into localStorage so every device follows the account.
    const synced = root.dataset.syncTheme;
    if (synced === 'LIGHT' || synced === 'DARK' || synced === 'SYSTEM') {
        try {
            if (synced === 'SYSTEM') localStorage.removeItem('theme');
            else localStorage.setItem('theme', synced.toLowerCase());
        } catch (e) { /* storage blocked */ }
        root.classList.toggle('dark', synced === 'DARK' || (synced === 'SYSTEM' && systemDark.matches));
    }

    updateLabel();
})();

// One-time pop-up message (e.g. "You're logged in"): close button, and it hides itself after 4 s.
(function () {
  const toast = document.getElementById('toast');
  if (!toast) return;
  const hide = () => {
    toast.classList.add('is-hiding');
    setTimeout(() => toast.remove(), 300);
  };
  toast.querySelector('.toast-close').addEventListener('click', hide);
  setTimeout(hide, 4000);
})();
