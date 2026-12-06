// Landing page animations: numbers count up, sections fade in, and the demo heatmap cycles
// through four example weeks. Nothing here is needed to use the page; with reduced motion
// (or without JavaScript) everything is shown in its final state.
(function () {
  const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  if (reduce || !('IntersectionObserver' in window)) return;

  const main = document.querySelector('.landing');
  main.classList.add('js-reveal');
  const revealer = new IntersectionObserver((entries) => {
    entries.forEach((e) => {
      if (e.isIntersecting) { e.target.classList.add('is-visible'); revealer.unobserve(e.target); }
    });
  }, { threshold: 0.15 });
  main.querySelectorAll('.reveal').forEach((el) => revealer.observe(el));

  // Count 0 → target in about a second.
  document.querySelectorAll('.count-up').forEach((el) => {
    const target = parseInt(el.dataset.target, 10);
    if (!target) return;
    const start = performance.now();
    const step = (now) => {
      const t = Math.min((now - start) / 1000, 1);
      el.textContent = Math.round(target * (1 - Math.pow(1 - t, 3)));
      if (t < 1) requestAnimationFrame(step);
    };
    requestAnimationFrame(step);
  });

  // Four example weeks: L = low, G = good, H = very high, N = not trained.
  const order = ['CHEST', 'SHOULDERS', 'TRAPS', 'BICEPS', 'TRICEPS', 'ABS', 'OBLIQUES', 'LATS', 'LOWER_BACK', 'GLUTES', 'QUADS', 'HAMSTRINGS', 'CALVES'];
  const weeks = ['GGLLLNNGLLLLN', 'GGLGGLNGLGGLL', 'HGGGGLLGGGGGL', 'GGGGGGLGGGGGG'];
  const css = { N: 'mm-none', L: 'mm-low', G: 'mm-good', H: 'mm-high' };
  const map = document.getElementById('demo-map');
  const label = document.getElementById('demo-week');
  if (!map) return;
  let week = 0;
  const show = () => {
    order.forEach((code, i) => {
      const g = map.querySelector('[data-muscle="' + code + '"]');
      if (g) g.setAttribute('class', css[weeks[week][i]]);
    });
    label.textContent = 'Week ' + (week + 1);
    week = (week + 1) % weeks.length;
  };
  show();
  setInterval(show, 2600);
})();
