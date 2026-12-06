// Live workout screen: saves each set with fetch() and runs the rest timer (FR-11, FR-12).
(function () {
  var root = document.getElementById('workout');
  if (!root) return;
  var workoutId = root.dataset.workoutId;
  var csrfToken = document.querySelector('meta[name="_csrf"]').content;
  var csrfHeader = document.querySelector('meta[name="_csrf_header"]').content;
  var errorBox = document.getElementById('workout-error');

  // ---------- talking to the server ----------
  function api(method, url, body) {
    var headers = { 'Content-Type': 'application/json' };
    headers[csrfHeader] = csrfToken; // Spring Security rejects JSON requests without this header
    return fetch(url, { method: method, headers: headers, body: body ? JSON.stringify(body) : undefined })
      .then(function (res) {
        if (res.redirected || res.status === 401) { window.location.reload(); throw new Error('Session expired'); }
        if (!res.ok) return res.json().catch(function () { return {}; }).then(function (j) {
          throw new Error(j.error || 'Could not save. Check your connection and try again.');
        });
        return res.status === 204 ? null : res.json();
      });
  }

  function showError(message) {
    errorBox.textContent = message;
    errorBox.classList.remove('hidden');
  }

  function values(row) {
    var weight = row.querySelector('[name=weight]').value.replace(',', '.');
    var reps = row.querySelector('[name=reps]').value;
    if (weight === '' || reps === '') return null;
    return { weightKg: Number(weight), reps: Number(reps) };
  }

  function markDone(row, done) {
    row.classList.toggle('is-done', done);
    row.querySelector('.done-btn').setAttribute('aria-pressed', String(done));
  }

  // ---------- ✓ button ----------
  root.addEventListener('click', function (e) {
    var btn = e.target.closest('.done-btn');
    if (!btn) return;
    unlockAudio(); // must happen inside the tap, see beep()
    var row = btn.closest('.set-row');
    var block = btn.closest('.exercise');
    var setId = row.dataset.setId;

    if (row.classList.contains('is-done') && setId) { // un-tick: delete the set
      api('DELETE', '/api/sets/' + setId).then(function () {
        row.dataset.setId = '';
        markDone(row, false);
      }).catch(function (err) { showError(err.message); });
      return;
    }
    var v = values(row);
    if (!v) { showError('Enter the weight and reps first (use 0 kg for bodyweight).'); return; }
    errorBox.classList.add('hidden');
    api('POST', '/api/workouts/' + workoutId + '/sets', {
      trainingExerciseId: Number(block.dataset.exerciseId),
      setNumber: Number(row.dataset.setNumber),
      weightKg: v.weightKg, reps: v.reps
    }).then(function (res) {
      row.dataset.setId = res.id;
      markDone(row, true);
      startTimer(Number(block.dataset.rest));
      prefillNext(row, v);
    }).catch(function (err) { showError(err.message); });
  });

  // Editing a set that is already saved updates it.
  root.addEventListener('change', function (e) {
    var row = e.target.closest('.set-row');
    if (!row || !row.dataset.setId) return;
    var v = values(row);
    if (v) api('PUT', '/api/sets/' + row.dataset.setId, v).catch(function (err) { showError(err.message); });
  });

  function prefillNext(row, v) {
    var next = row.nextElementSibling;
    if (next && !next.classList.contains('is-done') && next.querySelector('[name=weight]').value === '') {
      next.querySelector('[name=weight]').value = v.weightKg;
    }
  }

  // ---------- add / remove set ----------
  root.addEventListener('click', function (e) {
    var block = e.target.closest('.exercise');
    if (!block) return;
    var tbody = block.querySelector('tbody');
    if (e.target.closest('.add-set')) {
      var last = tbody.lastElementChild;
      var copy = last.cloneNode(true);
      var n = Number(last.dataset.setNumber) + 1;
      copy.dataset.setNumber = n;
      copy.dataset.setId = '';
      copy.classList.remove('is-done');
      copy.querySelector('td').textContent = n;
      copy.querySelectorAll('td')[1].textContent = '–';
      copy.querySelector('[name=weight]').setAttribute('aria-label', 'Set ' + n + ' weight in kg');
      copy.querySelector('[name=reps]').setAttribute('aria-label', 'Set ' + n + ' reps');
      var b = copy.querySelector('.done-btn');
      b.setAttribute('aria-pressed', 'false');
      b.setAttribute('aria-label', 'Mark set ' + n + ' as done');
      tbody.appendChild(copy);
    }
    if (e.target.closest('.remove-set')) {
      var row = tbody.lastElementChild;
      if (!row || tbody.children.length === 1) return;
      var remove = function () { row.remove(); };
      if (row.dataset.setId) api('DELETE', '/api/sets/' + row.dataset.setId).then(remove).catch(function (err) { showError(err.message); });
      else remove();
    }
  });

  // ---------- finish ----------
  document.getElementById('finish').addEventListener('click', function () {
    api('POST', '/api/workouts/' + workoutId + '/finish', { notes: document.getElementById('notes').value })
      .then(function (res) { clearTimer(); window.location.href = res.redirect; })
      .catch(function (err) { showError(err.message); });
  });

  // ---------- rest timer ----------
  // We store the END time, not a counter, so the timer stays correct after a reload or when the phone sleeps.
  var KEY = 'repup.rest.' + workoutId;
  var bar = document.getElementById('rest-timer');
  var timeEl = document.getElementById('rest-time');
  var announce = document.getElementById('rest-announce');
  var tick = null;
  var lastAnnounced = null;

  function load() { try { return Number(localStorage.getItem(KEY)) || 0; } catch (e) { return 0; } }
  function save(end) { try { localStorage.setItem(KEY, String(end)); } catch (e) { /* private mode */ } }
  var endAt = load();

  function startTimer(seconds) { endAt = Date.now() + seconds * 1000; save(endAt); run(); }
  function clearTimer() { endAt = 0; try { localStorage.removeItem(KEY); } catch (e) {} stop(); }
  function stop() { clearInterval(tick); tick = null; bar.classList.add('hidden'); }

  function format(s) { return Math.floor(s / 60) + ':' + String(s % 60).padStart(2, '0'); }

  function render() {
    var left = Math.max(0, Math.ceil((endAt - Date.now()) / 1000));
    timeEl.textContent = format(left);
    // Screen readers hear the time every 30 s and at 10 s, not every second.
    if ((left % 30 === 0 || left === 10) && left !== lastAnnounced && left > 0) {
      announce.textContent = format(left) + ' rest left';
      lastAnnounced = left;
    }
    if (left === 0) { done(); }
  }

  function run() {
    bar.classList.remove('hidden');
    bar.classList.remove('ring-2', 'ring-accent');
    lastAnnounced = null;
    clearInterval(tick);
    render();
    tick = setInterval(render, 250);
  }

  function done() {
    clearInterval(tick); tick = null;
    try { localStorage.removeItem(KEY); } catch (e) {}
    announce.textContent = 'Rest over. Time for your next set.';
    timeEl.textContent = 'Go!';
    bar.classList.add('ring-2', 'ring-accent');
    beep();
    if (navigator.vibrate) navigator.vibrate([200, 100, 200]); // Android only; iOS Safari has no vibration API
    setTimeout(function () { if (!tick) stop(); }, 4000);
  }

  // iPhones only allow sound from an AudioContext that was started during a tap.
  // So we create (or resume) it when ✓ is tapped, and reuse it when the timer ends.
  var audioCtx = null;
  function unlockAudio() {
    try {
      var Ctx = window.AudioContext || window.webkitAudioContext;
      if (!Ctx) return;
      if (!audioCtx) audioCtx = new Ctx();
      if (audioCtx.state === 'suspended') audioCtx.resume();
      var silent = audioCtx.createBuffer(1, 1, 22050); // play one silent sample to fully unlock it
      var src = audioCtx.createBufferSource();
      src.buffer = silent; src.connect(audioCtx.destination); src.start(0);
    } catch (e) { /* no audio available */ }
  }

  function beep() {
    if (!audioCtx) return;
    try {
      if (audioCtx.state === 'suspended') audioCtx.resume();
      [0, 0.35, 0.7].forEach(function (offset) { // three short beeps
        var t = audioCtx.currentTime + offset;
        var osc = audioCtx.createOscillator();
        var gain = audioCtx.createGain();
        osc.frequency.value = 880;
        gain.gain.setValueAtTime(0.5, t);
        gain.gain.exponentialRampToValueAtTime(0.001, t + 0.25);
        osc.connect(gain); gain.connect(audioCtx.destination);
        osc.start(t); osc.stop(t + 0.25);
      });
    } catch (e) { /* no audio available */ }
  }

  document.getElementById('rest-minus').addEventListener('click', function () {
    endAt = Math.max(Date.now(), endAt - 15000); save(endAt); render();
  });
  bar.addEventListener('click', unlockAudio);
  document.getElementById('rest-plus').addEventListener('click', function () {
    endAt += 15000; save(endAt); render();
  });
  document.getElementById('rest-skip').addEventListener('click', clearTimer);

  if (endAt > Date.now()) run(); // resume after a reload
})();
