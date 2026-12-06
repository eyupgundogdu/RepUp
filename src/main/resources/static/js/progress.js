// Draws the progress line chart with Chart.js (self-hosted, so the CSP stays 'self').
(function () {
  var canvas = document.getElementById('progress-chart');
  var dataEl = document.getElementById('chart-data');
  if (!canvas || !dataEl || !window.Chart) return;
  var data = JSON.parse(dataEl.textContent);

  // Colours come from the theme's CSS variables, so the chart matches light and dark mode.
  function css(name) { return getComputedStyle(document.documentElement).getPropertyValue(name).trim(); }

  var chart = null;
  function draw() {
    if (chart) chart.destroy();
    var text = css('--muted'), grid = css('--border');
    chart = new Chart(canvas, {
      type: 'line',
      data: {
        labels: data.labels,
        datasets: [
          { label: 'Top set (kg)', data: data.topWeight, borderColor: css('--accent'), backgroundColor: css('--accent'), tension: 0.2 },
          { label: 'Estimated 1RM (kg)', data: data.e1rm, borderColor: css('--highlight'), backgroundColor: css('--highlight'), borderDash: [6, 4], tension: 0.2, spanGaps: true }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? false : undefined,
        plugins: { legend: { labels: { color: text } } },
        scales: {
          x: { ticks: { color: text }, grid: { color: grid } },
          y: { ticks: { color: text }, grid: { color: grid }, beginAtZero: false }
        }
      }
    });
  }
  draw();
  // Redraw when the theme toggle changes the "dark" class.
  new MutationObserver(draw).observe(document.documentElement, { attributes: true, attributeFilter: ['class'] });
})();
