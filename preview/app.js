/* Simulated, offline-only UI behavior for the Video Splitter design showcase.
   No video bytes are read, uploaded, or encoded. */
(() => {
  const SOURCE_SECONDS = 320; // 05:20 placeholder
  const RING_CIRCUMFERENCE = 320.44;

  const state = {
    plan: 'duration',
    seconds: 60,
    equalCount: 5,
    mode: 'fast',
    trimOn: true,
    progress: 60,
    timer: null,
    exported: false,
    cancelled: false,
    shared: new Set(),
  };

  const $ = (sel, root = document) => root.querySelector(sel);
  const $$ = (sel, root = document) => [...root.querySelectorAll(sel)];
  const bind = (name) => $(`[data-bind="${name}"]`);
  const fmt = (sec) => {
    const s = Math.max(0, Math.round(sec));
    return `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
  };
  const reducedMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches === true;

  function computeParts() {
    if (state.plan === 'equal') {
      const n = Math.max(2, Math.min(8, state.equalCount));
      return Array.from({ length: n }, (_, i) => ({
        start: Math.floor((SOURCE_SECONDS * i) / n),
        end: Math.floor((SOURCE_SECONDS * (i + 1)) / n),
      }));
    }
    const parts = [];
    for (let start = 0; start < SOURCE_SECONDS; start += state.seconds) {
      parts.push({ start, end: Math.min(start + state.seconds, SOURCE_SECONDS) });
    }
    return parts;
  }

  function renderParts() {
    const parts = computeParts();
    const label = state.plan === 'equal'
      ? `${parts.length} equal parts · ${fmt(parts[0].end - parts[0].start)} each`
      : `${parts.length} parts · ${state.seconds}s each`;
    bind('ready-summary').textContent = label;
    bind('custom-value').textContent = String(state.seconds);
    bind('equal-count').textContent = `${state.equalCount} Parts`;
    bind('setting-duration').textContent = `${state.seconds}s`;
    bind('setting-mode').textContent = state.mode === 'fast' ? 'Fast' : 'Exact';

    const visible = parts.slice(0, 5);
    bind('parts-list').innerHTML = visible.map((p, idx) => `
      <div class="part-card">
        <div class="part-thumb"><img src="assets/scene-mountain-lake.jpg" alt=""></div>
        <div class="part-info"><strong>Part ${idx + 1}</strong><small>${fmt(p.start)} - ${fmt(p.end)} · ${(1.2 + idx * 0.05).toFixed(1)} MB</small></div>
        <svg><use href="#i-next"/></svg>
      </div>`).join('') + (parts.length > 5 ? `<div class="trim-times"><span>+ ${parts.length - 5} more part(s)</span><span>Hard limit checked</span></div>` : '');

    bind('mode-warning').classList.toggle('hidden', state.mode !== 'fast');
    bind('explain-fast').classList.toggle('selected', state.mode === 'fast');
    bind('explain-exact').classList.toggle('selected', state.mode === 'exact');

    renderResults(parts);
    if (!state.timer) renderExportState();
  }

  function renderResults(parts = computeParts()) {
    const total = parts.length;
    bind('results-summary').textContent = state.cancelled
      ? 'Canceled safely · validated parts kept'
      : `${total} parts exported successfully`;
    bind('results-list').innerHTML = parts.slice(0, 5).map((p, idx) => {
      const shared = state.shared.has(idx + 1);
      return `<div class="result-row ${shared ? 'shared' : ''}" data-part="${idx + 1}">
        <img src="assets/scene-mountain-lake.jpg" alt="">
        <div><strong>Part ${idx + 1}</strong><small>${fmt(p.start)} - ${fmt(p.end)}</small></div>
        <span class="size">${(1.2 + idx * 0.05).toFixed(1)} MB</span>
        <svg class="share-ico" data-share="${idx + 1}" title="Share part"><use href="#i-${shared ? 'check' : 'share'}"/></svg>
      </div>`;
    }).join('') + (total > 5 ? `<div class="trim-times"><span>+ ${total - 5} more validated part(s)</span><span>Movies/VideoSplitter</span></div>` : '');
  }

  function renderExportState() {
    const pct = Math.round(state.progress);
    bind('ring-pct').textContent = `${pct}%`;
    bind('ring-arc').setAttribute('stroke-dashoffset', String(RING_CIRCUMFERENCE * (1 - pct / 100)));
    bind('export-bar').style.width = `${pct}%`;

    const parts = computeParts();
    const total = Math.max(1, parts.length);
    const current = Math.min(total, Math.max(1, Math.ceil((pct / 100) * total)));
    bind('export-title').textContent = state.cancelled
      ? 'Canceled safely'
      : pct >= 100 ? 'Validated & published' : `Exporting Part ${current} of ${total}`;
    bind('export-sub').textContent = state.cancelled
      ? 'Temporary files removed · valid parts kept'
      : pct >= 100 ? 'All closed files passed hard-bound validation'
      : `About ${Math.max(1, Math.round((100 - pct) / 8))} sec remaining · validating closed files`;

    const steps = Array.from({ length: Math.min(total, 5) }, (_, i) => {
      const n = i + 1;
      const status = pct >= 100 || n < current ? 'done' : n === current ? 'active' : '';
      const text = pct >= 100 || n < current ? 'Done' : n === current ? 'In Progress' : 'Waiting';
      return `<div class="export-step ${status}"><span class="step-dot">${status === 'done' ? '<svg><use href="#i-check"/></svg>' : ''}</span><span>Part ${n} — ${text}</span></div>`;
    }).join('');
    bind('export-steps').innerHTML = steps;
  }

  function focusPhone(selector) {
    const phone = $(selector);
    if (!phone) return;
    phone.scrollIntoView({ behavior: reducedMotion ? 'auto' : 'smooth', block: 'center', inline: 'center' });
    phone.classList.remove('pulse-focus');
    void phone.offsetWidth;
    phone.classList.add('pulse-focus');
  }

  function startExportAnimation() {
    if (state.timer) clearInterval(state.timer);
    state.cancelled = false;
    state.exported = false;
    state.shared.clear();
    state.progress = 0;
    renderExportState();
    focusPhone('[data-screen="exporting"]');
    state.timer = setInterval(() => {
      state.progress += 10;
      if (state.progress >= 100) {
        state.progress = 100;
        clearInterval(state.timer);
        state.timer = null;
        state.exported = true;
        renderResults();
      }
      renderExportState();
    }, 420);
  }

  // Delegated click handling
  document.addEventListener('click', (event) => {
    const target = event.target.closest('[data-plan], [data-seconds], [data-mode], [data-action], [data-share], .result-row');
    if (!target) return;

    if (target.dataset.plan) {
      state.plan = target.dataset.plan;
      $$('[data-plan]').forEach((el) => el.classList.toggle('active', el === target));
      bind('duration-label').textContent = state.plan === 'equal' ? 'Choose Parts' : 'Choose Duration';
      renderParts();
      return;
    }
    if (target.dataset.seconds) {
      state.seconds = Number(target.dataset.seconds);
      state.plan = 'duration';
      $$('[data-plan]').forEach((el) => el.classList.toggle('active', el.dataset.plan === 'duration'));
      $$('[data-seconds]').forEach((el) => el.classList.toggle('active', el === target));
      bind('duration-label').textContent = 'Choose Duration';
      renderParts();
      return;
    }
    if (target.dataset.mode) {
      state.mode = target.dataset.mode;
      $$('[data-mode]').forEach((el) => el.classList.toggle('active', el.dataset.mode === state.mode));
      renderParts();
      return;
    }
    if (target.dataset.share) {
      const n = Number(target.dataset.share);
      if (state.shared.has(n)) state.shared.delete(n); else state.shared.add(n);
      renderResults();
      return;
    }

    switch (target.dataset.action) {
      case 'pick': focusPhone('[data-screen="preview"]'); break;
      case 'goto-home': focusPhone('[data-screen="home"]'); break;
      case 'goto-edit': focusPhone('[data-screen="editor"]'); break;
      case 'goto-review': focusPhone('[data-screen="review"]'); break;
      case 'export': startExportAnimation(); break;
      case 'cancel':
        if (state.timer) clearInterval(state.timer);
        state.timer = null;
        state.cancelled = true;
        renderExportState();
        renderResults();
        break;
      case 'parts-minus': state.equalCount = Math.max(2, state.equalCount - 1); state.plan = 'equal'; $$('[data-plan]').forEach((el) => el.classList.toggle('active', el.dataset.plan === 'equal')); bind('duration-label').textContent = 'Choose Parts'; renderParts(); break;
      case 'parts-plus': state.equalCount = Math.min(8, state.equalCount + 1); state.plan = 'equal'; $$('[data-plan]').forEach((el) => el.classList.toggle('active', el.dataset.plan === 'equal')); bind('duration-label').textContent = 'Choose Parts'; renderParts(); break;
      case 'toggle-trim': state.trimOn = !state.trimOn; target.classList.toggle('on', state.trimOn); break;
      case 'save-clip': focusPhone('[data-screen="results"]'); break;
      case 'open-folder': focusPhone('[data-screen="safety"]'); break;
      case 'share-all':
        computeParts().forEach((_, i) => state.shared.add(i + 1));
        renderResults();
        break;
      default: break;
    }
  });

  renderParts();
  renderExportState();
})();
