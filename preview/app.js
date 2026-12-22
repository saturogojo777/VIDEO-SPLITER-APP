(() => {
  const state = {
    step: 1,
    mode: 'fast',
    duration: 203,
    maximum: 90,
    spacing: 2,
    planType: 'duration',
    parts: [],
    timer: null,
  };

  const $ = (selector) => document.querySelector(selector);
  const $$ = (selector) => [...document.querySelectorAll(selector)];
  const formatTime = (seconds) => {
    const total = Math.max(0, Math.round(seconds));
    return `${String(Math.floor(total / 60)).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`;
  };
  const clampNumber = (value, fallback, min, max) => {
    const parsed = Number(value);
    return Number.isFinite(parsed) ? Math.min(max, Math.max(min, parsed)) : fallback;
  };

  function setStep(step) {
    state.step = step;
    ['choose', 'plan', 'export', 'results'].forEach((name, index) => {
      $(`#${name}-panel`).classList.toggle('hidden', index + 1 !== step);
    });
    $$('.step').forEach((button) => button.classList.toggle('active', Number(button.dataset.step) === step));
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  function readInputs() {
    state.duration = clampNumber($('#duration').value, 203, 2, 3600);
    state.maximum = clampNumber($('#maximum').value, 90, 1, 3600);
    state.spacing = clampNumber($('#keyframe-spacing').value, 2, 0.5, 30);
    state.planType = $('#plan-type').value;
  }

  function makeParts() {
    readInputs();
    let start = 0;
    let end = state.duration;
    if (state.planType === 'trim') {
      start = Math.min(12, Math.max(0, state.duration - 1));
      end = Math.min(102, state.duration);
    }
    const available = Math.max(1, end - start);
    const limit = state.maximum;
    const planned = [];

    if (state.planType === 'equal') {
      const count = 3;
      for (let index = 0; index < count; index += 1) {
        const a = start + (available * index) / count;
        const b = start + (available * (index + 1)) / count;
        planned.push({ start: a, end: b, target: b, moved: false });
      }
    } else {
      while (start < end - 0.001 && planned.length < 100) {
        let target = Math.min(start + limit, end);
        let safeEnd = target;
        let moved = false;
        if (state.mode === 'fast' && target < end) {
          safeEnd = Math.floor((target + 0.00001) / state.spacing) * state.spacing;
          if (safeEnd <= start + 0.05) safeEnd = Math.min(end, start + limit);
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

  function renderPlan() {
    const container = $('#parts');
    const warning = $('#plan-warning');
    const moved = state.parts.some((part) => part.moved);
    const over = state.parts.some((part) => part.end - part.start > state.maximum + 0.001);
    $('#part-count').textContent = `${state.parts.length} part${state.parts.length === 1 ? '' : 's'}`;
    container.innerHTML = state.parts.map((part) => {
      const length = part.end - part.start;
      const note = part.moved ? `Fast moved the boundary back from ${formatTime(part.target)}` : 'Within hard maximum';
      return `<div class="part-row"><span class="part-number">${String(part.index).padStart(2, '0')}</span><div><strong>part${String(part.index).padStart(2, '0')}of${String(state.parts.length).padStart(2, '0')}.mp4</strong><small>${formatTime(part.start)} → ${formatTime(part.end)} · ${note}</small></div><span class="part-time">${length.toFixed(1)} s</span></div>`;
    }).join('');
    warning.classList.toggle('visible', moved || over);
    if (over) {
      warning.textContent = 'This demo plan is over the hard maximum and would be rejected before gallery publication.';
    } else if (moved) {
      warning.textContent = 'Fast backs boundaries up to safe keyframes. The shorter parts are visible here; it never moves a boundary later than the maximum.';
    } else if (state.mode === 'exact') {
      warning.textContent = 'Exact will re-encode in the Android app. The requested cut is shown, but device support and actual output still require validation.';
    } else {
      warning.textContent = '';
    }

    const exact = state.mode === 'exact';
    $('#explainer-title').textContent = exact ? 'Exact mode' : 'Fast mode';
    $('#explainer-copy').textContent = exact
      ? 'Exact aims for the requested timing by re-encoding. It can be slower, lossy, and device-dependent, so the result must still pass the hard-bound validator.'
      : 'Fast keeps original bits and is quick, but a requested cut can move earlier. It never moves later than the hard maximum.';
  }

  function renderResults(cancelled = false) {
    $('#results-title').textContent = cancelled ? 'Export cancelled safely' : 'Ready results';
    $('#results-copy').textContent = cancelled
      ? 'The Android app will delete the private temporary file and keep any earlier valid parts. This preview created no files.'
      : 'In the Android app, these files would be published only after validation. This preview created no files.';
    $('#result-list').innerHTML = state.parts.map((part) => `<div class="result-row"><span class="part-number">${String(part.index).padStart(2, '0')}</span><div><strong>holiday_part${String(part.index).padStart(2, '0')}of${String(state.parts.length).padStart(2, '0')}.mp4</strong><small>${formatTime(part.start)} → ${formatTime(part.end)} · ${state.mode === 'fast' ? 'copied' : 're-encoded'}</small></div><span class="tag">${cancelled && part.index > 1 ? 'not written' : 'validated demo'}</span></div>`).join('');
  }

  function startExport() {
    if (!state.parts.length) makeParts();
    setStep(3);
    $('#export-mode').textContent = state.mode === 'fast' ? 'Fast' : 'Exact';
    $('#export-title').textContent = 'Preparing private temporary files…';
    $('#export-detail').textContent = 'The Android app will validate each part before gallery publication.';
    $('#progress-bar').style.width = '0%';
    $('#progress-percent').textContent = '0%';
    $('#progress-part').textContent = `Part 1 of ${state.parts.length}`;
    $$('.check-dot').forEach((dot) => dot.classList.remove('done'));
    let progress = 0;
    clearInterval(state.timer);
    state.timer = setInterval(() => {
      progress += 10;
      const current = Math.min(state.parts.length, Math.max(1, Math.ceil((progress / 100) * state.parts.length)));
      $('#progress-bar').style.width = `${progress}%`;
      $('#progress-percent').textContent = `${progress}%`;
      $('#progress-part').textContent = progress >= 100 ? `${state.parts.length} of ${state.parts.length} parts` : `Part ${current} of ${state.parts.length}`;
      if (progress >= 35) $('#check-bound').classList.add('done');
      if (progress >= 55) $('#check-source').classList.add('done');
      if (progress >= 80) $('#check-gallery').classList.add('done');
      if (progress >= 100) {
        clearInterval(state.timer);
        $('#export-title').textContent = 'Validation complete';
        $('#export-detail').textContent = 'No file was created by this design preview. The Android flow will now show results.';
        setTimeout(() => { renderResults(); setStep(4); }, 350);
      }
    }, 100);
  }

  $('#video-file').addEventListener('change', (event) => {
    const file = event.target.files[0];
    if (file) {
      $('#file-name').textContent = file.name;
      $('#file-meta').textContent = 'Local name only · not uploaded · demo duration remains editable';
    }
  });
  $$('.mode-card').forEach((button) => button.addEventListener('click', () => {
    state.mode = button.dataset.mode;
    $$('.mode-card').forEach((card) => card.classList.toggle('selected', card === button));
    makeParts();
  }));
  $('#plan-type').addEventListener('change', makeParts);
  ['duration', 'maximum', 'keyframe-spacing'].forEach((id) => $(`#${id}`).addEventListener('input', makeParts));
  $('[data-next="2"]').addEventListener('click', () => { makeParts(); setStep(2); });
  $$('.back-button').forEach((button) => button.addEventListener('click', () => setStep(Number(button.dataset.back))));
  $('#build-plan').addEventListener('click', makeParts);
  $('#start-export').addEventListener('click', startExport);
  $('#cancel-export').addEventListener('click', () => { clearInterval(state.timer); renderResults(true); setStep(4); });
  $('#start-over').addEventListener('click', () => { makeParts(); setStep(2); });
  $$('.step').forEach((button) => button.addEventListener('click', () => {
    const target = Number(button.dataset.step);
    if (target === 1 || target <= state.step) setStep(target);
  }));

  makeParts();
})();
