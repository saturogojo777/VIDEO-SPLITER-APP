(() => {
  const state = {
    step: 1,
    mode: localStorage.getItem('video-splitter-mode') || 'fast',
    plan: 'split',
    duration: 203,
    maximum: Number(localStorage.getItem('video-splitter-duration')) || 60,
    spacing: 2,
    trimStart: 12,
    trimEnd: 102,
    scenario: 'success',
    parts: [],
    statuses: [],
    timer: null,
    progress: 0,
    failedIndex: null,
    canceled: false,
    shared: new Set(),
  };

  const $ = (selector) => document.querySelector(selector);
  const $$ = (selector) => [...document.querySelectorAll(selector)];
  const formatTime = (seconds) => {
    const total = Math.max(0, Math.round(seconds));
    return `${String(Math.floor(total / 60)).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`;
  };
  const clamp = (value, fallback, min, max) => {
    const number = Number(value);
    return Number.isFinite(number) ? Math.min(max, Math.max(min, number)) : fallback;
  };
  const reducedMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches === true;
  const screenNames = ['Home', 'Choose Video', 'Editor', 'Review Parts', 'Exporting', 'Results'];
  const screenCopies = [
    'Start with a local video. The native app keeps the source URI read-only.',
    'Pick a local placeholder and keep the original outside the export path.',
    'Set 15, 30, 60, 90 seconds or a custom duration; then choose Fast or Exact.',
    'See every part and every honest Fast boundary warning before export.',
    'Watch notification-style progress, validation checks, and a safe Cancel action.',
    'Share only validated outputs; retry a partial failure without losing earlier parts.',
  ];

  function scrollToTop() {
    window.scrollTo({ top: 0, behavior: reducedMotion ? 'auto' : 'smooth' });
  }

  function setStep(step) {
    state.step = step;
    $('#settings-panel').classList.add('hidden');
    ['home', 'choose', 'edit', 'review', 'export', 'results'].forEach((name, index) => {
      $(`#${name}-panel`).classList.toggle('hidden', index + 1 !== step);
    });
    $$('.app-step').forEach((button) => {
      const target = Number(button.dataset.step);
      button.classList.toggle('active', target === step);
      button.classList.toggle('complete', target < step);
      button.setAttribute('aria-current', target === step ? 'step' : 'false');
    });
    $('#app-bar-title').textContent = screenNames[step - 1] || 'Video Splitter';
    $('#companion-screen').textContent = screenNames[step - 1] || 'Home';
    $('#companion-copy').textContent = screenCopies[step - 1] || screenCopies[0];
    if (step === 4) renderReviewParts();
    if (step === 6) renderResults();
    scrollToTop();
  }

  function showSettings() {
    ['home', 'choose', 'edit', 'review', 'export', 'results'].forEach((name) => $(`#${name}-panel`).classList.add('hidden'));
    $('#settings-panel').classList.remove('hidden');
    $('#app-bar-title').textContent = 'Settings & About';
    $('#companion-screen').textContent = 'Settings & About';
    $('#companion-copy').textContent = 'Light or dark Material 3 theme, local defaults, privacy pledge, and open-source notices.';
    $('#settings-mode').value = localStorage.getItem('video-splitter-mode') || 'fast';
    $('#settings-duration').value = localStorage.getItem('video-splitter-duration') || '30';
    $('#settings-privacy').checked = localStorage.getItem('video-splitter-privacy') === 'true';
    scrollToTop();
  }

  function applyTheme(theme, announce = false) {
    const next = theme === 'dark' ? 'dark' : 'light';
    document.documentElement.dataset.theme = next;
    localStorage.setItem('video-splitter-theme', next);
    $$('.theme-toggle').forEach((button) => {
      const isDark = next === 'dark';
      const glyph = button.querySelector('.theme-glyph');
      const label = button.querySelector('.theme-label');
      if (glyph) glyph.textContent = isDark ? '☀' : '☾';
      if (label) label.textContent = isDark ? 'Light' : 'Dark';
      button.setAttribute('aria-label', isDark ? 'Switch to light theme' : 'Switch to dark theme');
    });
    if (announce) showToast(`${next === 'dark' ? 'Dark' : 'Light'} Material 3 theme applied.`);
  }

  function readInputs() {
    state.duration = clamp($('#duration').value, 203, 2, 3600);
    state.maximum = clamp($('#maximum').value, 60, 1, 3600);
    state.spacing = clamp($('#keyframe-spacing').value, 2, 0.5, 30);
    state.trimStart = clamp($('#trim-start').value, 12, 0, Math.max(1, state.duration - 1));
    state.trimEnd = clamp($('#trim-end').value, 102, state.trimStart + 1, state.duration);
    $('#trim-start').max = state.duration;
    $('#trim-end').max = state.duration;
    if (state.trimEnd <= state.trimStart) state.trimEnd = Math.min(state.duration, state.trimStart + 1);
  }

  function makeParts() {
    readInputs();
    const planned = [];
    let start = state.plan === 'trim' ? state.trimStart : 0;
    const end = state.plan === 'trim' ? state.trimEnd : state.duration;
    const limit = state.maximum;

    if (state.plan === 'trim') {
      const target = end;
      let safeEnd = end;
      let moved = false;
      if (state.mode === 'fast' && end - start > state.spacing) {
        safeEnd = Math.max(start + 1, Math.floor((end - state.spacing) / state.spacing) * state.spacing);
        moved = Math.abs(safeEnd - target) > 0.05;
      }
      planned.push({ start, end: safeEnd, target, moved });
    } else {
      while (start < end - 0.001 && planned.length < 100) {
        const target = Math.min(start + limit, end);
        let safeEnd = target;
        let moved = false;
        if (state.mode === 'fast' && target < end) {
          safeEnd = Math.max(start + 1, Math.floor((target - state.spacing) / state.spacing) * state.spacing);
          moved = Math.abs(safeEnd - target) > 0.05;
        }
        if (safeEnd <= start + 0.001) safeEnd = Math.min(end, start + limit);
        planned.push({ start, end: safeEnd, target, moved });
        start = safeEnd;
      }
    }

    state.parts = planned.map((part, index) => ({ ...part, index: index + 1 }));
    renderPlan();
  }

  function filenameFor(part) {
    return state.plan === 'trim' ? 'trimmed_highlight.mp4' : `part${String(part.index).padStart(2, '0')}of${String(state.parts.length).padStart(2, '0')}.mp4`;
  }

  function renderPlan() {
    const moved = state.parts.some((part) => part.moved);
    const over = state.parts.some((part) => part.end - part.start > state.maximum + 0.001);
    const planLabel = state.plan === 'trim' ? 'trimmed range' : `${state.parts.length} part${state.parts.length === 1 ? '' : 's'}`;
    $('#part-count').textContent = planLabel;
    $('#review-count').textContent = planLabel;
    $('#trim-controls').classList.toggle('hidden', state.plan !== 'trim');
    $('#split-controls').classList.toggle('hidden', state.plan === 'trim');
    $('#trim-start-value').textContent = formatTime(state.trimStart);
    $('#trim-end-value').textContent = formatTime(state.trimEnd);

    $('#parts').innerHTML = state.parts.map((part) => {
      const length = part.end - part.start;
      const note = part.moved ? `Fast backs boundary up from ${formatTime(part.target)}` : 'within hard maximum';
      return `<div class="part-row"><span class="part-number">${String(part.index).padStart(2, '0')}</span><div><strong>${filenameFor(part)}</strong><small>${formatTime(part.start)} → ${formatTime(part.end)} · ${note}</small></div><span class="part-time">${length.toFixed(1)} s</span></div>`;
    }).join('');

    const warning = $('#plan-warning');
    const reviewWarning = $('#review-warning');
    const warningText = over
      ? 'This candidate exceeds the hard maximum and would be rejected before gallery publication.'
      : moved
        ? 'Boundary warning: Fast backs the requested cut up to a safe keyframe. The shorter result is intentional and visible.'
        : state.mode === 'exact'
          ? 'Exact requests the shown timing by re-encoding. The closed output still has to pass video and audio validation.'
          : 'The requested boundaries are currently inside the hard maximum.';
    warning.textContent = warningText;
    warning.classList.toggle('visible', moved || over || state.mode === 'exact');
    reviewWarning.textContent = warningText;
    reviewWarning.classList.toggle('visible', moved || over || state.mode === 'exact');
    $('#review-file').textContent = $('#file-name').textContent;
    $('#review-mode').textContent = state.mode === 'fast' ? 'Fast' : 'Exact';
    $('#review-mode-detail').textContent = state.mode === 'fast' ? 'keyframe-safe copy path' : 'timing-first re-encode path';
    $('#review-limit').textContent = state.plan === 'trim' ? `${formatTime(state.trimStart)}–${formatTime(state.trimEnd)}` : `${state.maximum} s`;
  }

  function renderReviewParts() {
    makeParts();
    $('#review-parts').innerHTML = state.parts.map((part) => `<div class="part-row"><span class="part-number">${String(part.index).padStart(2, '0')}</span><div><strong>${filenameFor(part)}</strong><small>${formatTime(part.start)} → ${formatTime(part.end)} · ${state.mode === 'fast' ? 'copy path' : 're-encode path'}</small></div><span class="part-time">${(part.end - part.start).toFixed(1)} s</span></div>`).join('');
  }

  function resetStatuses() {
    state.statuses = state.parts.map(() => 'queued');
    state.failedIndex = null;
    state.canceled = false;
    state.shared = new Set();
  }

  function renderQueue() {
    $('#export-queue').innerHTML = state.parts.map((part, index) => {
      const status = state.statuses[index] || 'queued';
      const labels = { queued: 'Queued', processing: 'Processing', validated: 'Validated', failed: 'Needs retry', canceled: 'Canceled' };
      const icons = { queued: '·', processing: '…', validated: '✓', failed: '!', canceled: '×' };
      return `<div class="queue-row ${status}"><span class="queue-icon">${icons[status]}</span><div><strong>${filenameFor(part)}</strong><small>${formatTime(part.start)} → ${formatTime(part.end)} · ${labels[status]}</small></div><span class="queue-status">${labels[status]}</span></div>`;
    }).join('');
  }

  function renderIntegrity(progress) {
    $('#check-bound').classList.toggle('done', progress >= 35 || state.statuses.includes('validated'));
    $('#check-source').classList.toggle('done', progress >= 55 || state.statuses.includes('validated'));
    $('#check-gallery').classList.toggle('done', progress >= 80 && state.failedIndex === null && !state.canceled);
  }

  function updateExportCopy(title, detail) {
    $('#export-detail-title').textContent = title;
    $('#export-detail').textContent = detail;
    const part = state.parts.length ? Math.min(state.parts.length, Math.max(1, Math.ceil((state.progress / 100) * state.parts.length))) : 1;
    $('#notification-copy').textContent = `${title} · Part ${part} of ${Math.max(1, state.parts.length)} · ${detail}`;
  }

  function updateProgress(progress) {
    state.progress = Math.min(100, progress);
    const total = Math.max(1, state.parts.length);
    const current = Math.min(total - 1, Math.floor((state.progress / 100) * total));
    state.statuses = state.statuses.map((status, index) => {
      if (status === 'failed' || status === 'canceled') return status;
      if (index < current) return 'validated';
      if (index === current && state.progress < 100) return 'processing';
      return 'queued';
    });
    $('#progress-bar').style.width = `${state.progress}%`;
    $('#progress-percent').textContent = `${Math.round(state.progress)}%`;
    $('#progress-part').textContent = `${Math.min(total, current + 1)} of ${total} parts`;
    renderQueue();
    renderIntegrity(state.progress);
  }

  function finishExport() {
    clearInterval(state.timer);
    state.timer = null;
    state.progress = 100;
    state.statuses = state.parts.map(() => 'validated');
    state.failedIndex = null;
    renderQueue();
    renderIntegrity(100);
    $('#progress-bar').style.width = '100%';
    $('#progress-percent').textContent = '100%';
    $('#progress-part').textContent = `${state.parts.length} of ${state.parts.length} parts`;
    updateExportCopy('Validation complete', 'Every simulated part passed. In Android, only then would gallery publication begin.');
    $('#cancel-export').classList.add('hidden');
    $('#notification-cancel').classList.add('hidden');
    $('#view-results').classList.remove('hidden');
    $('#retry-export').classList.add('hidden');
  }

  function startExport() {
    makeParts();
    resetStatuses();
    state.scenario = $('#scenario').value;
    setStep(5);
    $('#export-mode').textContent = state.mode === 'fast' ? 'Fast' : 'Exact';
    $('#cancel-export').classList.remove('hidden');
    $('#notification-cancel').classList.remove('hidden');
    $('#view-results').classList.add('hidden');
    $('#retry-export').classList.add('hidden');
    updateProgress(0);
    updateExportCopy('Preparing private temporary files…', 'No video is being encoded in this page.');
    clearInterval(state.timer);
    state.timer = window.setInterval(() => {
      const increment = state.mode === 'exact' ? 7 : 11;
      updateProgress(state.progress + increment);
      const current = Math.floor((state.progress / 100) * state.parts.length);
      updateExportCopy(current ? `Validating Part ${Math.min(current + 1, state.parts.length)}…` : 'Preparing private temporary files…', current ? 'Bounds and closed-track checks are simulated.' : 'No video is being encoded in this page.');
      if (state.progress >= 100) {
        if (state.scenario === 'partial' && state.parts.length > 1) failExport();
        else finishExport();
      }
    }, reducedMotion ? 160 : 360);
  }

  function failExport() {
    clearInterval(state.timer);
    state.timer = null;
    state.failedIndex = Math.min(1, state.parts.length - 1);
    state.statuses = state.parts.map((_, index) => index < state.failedIndex ? 'validated' : index === state.failedIndex ? 'failed' : 'queued');
    renderQueue();
    renderIntegrity(84);
    $('#cancel-export').classList.add('hidden');
    $('#notification-cancel').classList.add('hidden');
    $('#view-results').classList.remove('hidden');
    $('#retry-export').classList.remove('hidden');
    updateExportCopy('One part needs a retry', 'Part 02 failed validation in this demo; earlier valid parts remain safe.');
    showToast('Partial result: Part 02 needs a retry.');
  }

  function cancelExport() {
    clearInterval(state.timer);
    state.timer = null;
    state.canceled = true;
    const completed = Math.max(0, Math.floor((state.progress / 100) * state.parts.length));
    state.statuses = state.parts.map((_, index) => index < completed ? 'validated' : 'canceled');
    state.failedIndex = null;
    renderQueue();
    $('#cancel-export').classList.add('hidden');
    $('#notification-cancel').classList.add('hidden');
    $('#view-results').classList.remove('hidden');
    $('#retry-export').classList.add('hidden');
    updateExportCopy('Export canceled safely', 'Temporary work would be cleaned up. Any validated parts remain available; unfinished parts are not published.');
    renderIntegrity(state.progress);
    showToast('Canceled. Earlier validated parts are still safe.');
  }

  function retryFailed() {
    if (state.failedIndex === null) return;
    const retryIndex = state.failedIndex;
    state.statuses[retryIndex] = 'processing';
    state.failedIndex = retryIndex;
    setStep(5);
    $('#cancel-export').classList.add('hidden');
    $('#notification-cancel').classList.remove('hidden');
    $('#view-results').classList.add('hidden');
    $('#retry-export').classList.add('hidden');
    updateExportCopy(`Retrying Part ${String(retryIndex + 1).padStart(2, '0')}…`, 'Only the failed part is being retried in this simulation.');
    renderQueue();
    window.setTimeout(() => {
      state.statuses[retryIndex] = 'validated';
      state.failedIndex = null;
      updateExportCopy('Retry validated', 'The recovered part is now safe to include in the ordered results.');
      renderQueue();
      $('#notification-cancel').classList.add('hidden');
      $('#view-results').classList.remove('hidden');
      showToast(`Part ${String(retryIndex + 1).padStart(2, '0')} validated on retry.`);
    }, reducedMotion ? 100 : 900);
  }

  function renderResults() {
    const canceled = state.canceled;
    const partial = state.failedIndex !== null || state.statuses.includes('failed');
    const validated = state.statuses.filter((status) => status === 'validated').length;
    $('#results-title').textContent = canceled ? 'Export canceled safely' : partial ? 'Some parts are ready' : 'Ready to share';
    $('#results-copy').textContent = canceled
      ? `${validated} validated part${validated === 1 ? '' : 's'} remain available. Unfinished temporary work would be cleaned up.`
      : partial
        ? `${validated} part${validated === 1 ? '' : 's'} passed validation. Part 02 is retained as a retry, not silently dropped.`
        : 'Only validated demo outputs appear here. The prototype created no files.';
    $('#result-banner').classList.toggle('partial', partial || canceled);
    $('#result-banner .result-icon').textContent = partial ? '!' : canceled ? '×' : '✓';
    $('#result-banner strong').textContent = partial ? 'Partial success is still useful.' : canceled ? 'Canceled work stays private.' : 'Nothing reaches the gallery early.';
    $('#result-banner span:not(.result-icon)').textContent = partial ? 'Earlier valid parts stay shareable while the failed part offers a clear retry.' : canceled ? 'A cancel action cleans up unfinished work and preserves only completed validation.' : 'In the Android app, a validated output would be published privately and then made visible.';
    $('#result-list').innerHTML = state.parts.map((part, index) => {
      const status = state.statuses[index] || 'queued';
      const valid = status === 'validated';
      const failed = status === 'failed';
      const tag = valid ? (state.shared.has(index) ? 'shared in demo' : 'validated') : failed ? 'retry needed' : status === 'canceled' ? 'not written' : 'not reached';
      return `<div class="result-row ${valid ? 'valid' : failed ? 'failed' : ''}"><span class="part-number">${String(part.index).padStart(2, '0')}</span><div><strong>${filenameFor(part)}</strong><small>${formatTime(part.start)} → ${formatTime(part.end)} · ${state.mode === 'fast' ? 'copy path' : 're-encode path'}</small></div><span class="tag ${valid ? 'tag-green' : failed ? 'tag-danger' : 'tag-neutral'}">${tag}</span>${valid ? `<button class="row-preview" data-preview="${index}">Preview</button><button class="row-share" data-share="${index}">Share</button>` : ''}</div>`;
    }).join('');
    $('#retry-result').classList.toggle('hidden', !partial);
    $('#share-next').disabled = validated === 0;
    $('#share-all').disabled = validated === 0;
    $$('.row-share').forEach((button) => button.addEventListener('click', () => shareOne(Number(button.dataset.share))));
    $$('.row-preview').forEach((button) => button.addEventListener('click', () => previewOne(Number(button.dataset.preview))));
  }

  function previewOne(index) {
    const part = state.parts[index];
    if (!part || state.statuses[index] !== 'validated') return;
    $('#preview-name').textContent = filenameFor(part);
    $('#quick-preview').classList.remove('hidden');
    showToast('Quick playback is simulated; no media file is opened in this browser preview.');
  }

  function shareOne(index) {
    if (state.statuses[index] !== 'validated') return;
    state.shared.add(index);
    renderResults();
    showToast(`Part ${String(index + 1).padStart(2, '0')} is ready for the WhatsApp share handoff.`);
  }

  function shareNext() {
    const index = state.statuses.findIndex((status, i) => status === 'validated' && !state.shared.has(i));
    if (index >= 0) shareOne(index);
    else showToast('All validated parts are already selected in this demo.');
  }

  function shareAll() {
    state.statuses.forEach((status, index) => { if (status === 'validated') state.shared.add(index); });
    renderResults();
    showToast('All validated parts are selected in order for sharing.');
  }

  function showToast(message) {
    const toast = $('#toast');
    toast.textContent = message;
    toast.classList.add('show');
    window.clearTimeout(showToast.timer);
    showToast.timer = window.setTimeout(() => toast.classList.remove('show'), 2800);
  }

  function restart() {
    clearInterval(state.timer);
    state.step = 1;
    state.mode = localStorage.getItem('video-splitter-mode') || 'fast';
    state.plan = 'split';
    state.failedIndex = null;
    state.canceled = false;
    state.shared = new Set();
    $('#quick-preview').classList.add('hidden');
    setStep(1);
  }

  $('#video-file').addEventListener('change', (event) => {
    const file = event.target.files[0];
    if (!file) return;
    $('#file-name').textContent = file.name;
    $('#file-meta').textContent = 'Local name only · not uploaded · demo duration remains editable';
  });
  $$('.mode-card').forEach((button) => button.addEventListener('click', () => {
    state.mode = button.dataset.mode;
    $$('.mode-card').forEach((card) => card.classList.toggle('selected', card === button));
    makeParts();
  }));
  $$('.segment').forEach((button) => button.addEventListener('click', () => {
    state.plan = button.dataset.plan;
    $$('.segment').forEach((segment) => segment.classList.toggle('selected', segment === button));
    makeParts();
  }));
  $$('.chip').forEach((button) => button.addEventListener('click', () => {
    $('#maximum').value = button.dataset.limit;
    makeParts();
  }));
  ['duration', 'maximum', 'keyframe-spacing', 'trim-start', 'trim-end'].forEach((id) => $(`#${id}`).addEventListener('input', makeParts));
  $('#scenario').addEventListener('change', (event) => { state.scenario = event.target.value; });
  $('#settings-mode').addEventListener('change', (event) => {
    localStorage.setItem('video-splitter-mode', event.target.value);
    state.mode = event.target.value;
    $$('.mode-card').forEach((card) => card.classList.toggle('selected', card.dataset.mode === state.mode));
    makeParts();
  });
  $('#settings-duration').addEventListener('change', (event) => {
    localStorage.setItem('video-splitter-duration', event.target.value);
    $('#maximum').value = event.target.value;
    makeParts();
  });
  $('#settings-privacy').addEventListener('change', (event) => { localStorage.setItem('video-splitter-privacy', String(event.target.checked)); });
  $('#settings-open').addEventListener('click', showSettings);
  $$('[data-action="theme"]').forEach((button) => button.addEventListener('click', () => applyTheme(document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark', true)));
  $('#notification-cancel').addEventListener('click', cancelExport);
  $('#cancel-export').addEventListener('click', cancelExport);
  $('#view-results').addEventListener('click', () => { renderResults(); setStep(6); });
  $('#retry-export').addEventListener('click', retryFailed);
  $('#retry-result').addEventListener('click', retryFailed);
  $('#share-next').addEventListener('click', shareNext);
  $('#share-all').addEventListener('click', shareAll);
  $('#close-preview').addEventListener('click', () => $('#quick-preview').classList.add('hidden'));
  $$('.app-step').forEach((button) => button.addEventListener('click', () => {
    const target = Number(button.dataset.step);
    if (target === 1 || target < state.step || target === state.step) setStep(target);
  }));
  $$('[data-action="home"]').forEach((button) => button.addEventListener('click', (event) => { event.preventDefault(); setStep(1); }));
  $$('[data-action="start"]').forEach((button) => button.addEventListener('click', () => setStep(2)));
  $$('[data-action="hero-preview"]').forEach((button) => button.addEventListener('click', () => { setStep(1); }));
  $$('[data-action="review-states"]').forEach((button) => button.addEventListener('click', () => { setStep(4); showToast('Choose “Part 02 fails validation” to explore retry.'); }));
  $$('[data-action="back-home"]').forEach((button) => button.addEventListener('click', () => setStep(1)));
  $$('[data-action="to-edit"]').forEach((button) => button.addEventListener('click', () => { makeParts(); setStep(3); }));
  $$('[data-action="back-choose"]').forEach((button) => button.addEventListener('click', () => setStep(2)));
  $$('[data-action="to-review"]').forEach((button) => button.addEventListener('click', () => { makeParts(); setStep(4); }));
  $$('[data-action="back-edit"]').forEach((button) => button.addEventListener('click', () => setStep(3)));
  $$('[data-action="start-export"]').forEach((button) => button.addEventListener('click', startExport));
  $$('[data-action="back-review"]').forEach((button) => button.addEventListener('click', () => setStep(4)));
  $$('[data-action="restart"]').forEach((button) => button.addEventListener('click', restart));

  const initialTheme = localStorage.getItem('video-splitter-theme') || (window.matchMedia?.('(prefers-color-scheme: dark)').matches ? 'dark' : 'light');
  applyTheme(initialTheme);
  $('#maximum').value = state.maximum;
  $$('.mode-card').forEach((card) => card.classList.toggle('selected', card.dataset.mode === state.mode));
  makeParts();
  setStep(1);
})();
