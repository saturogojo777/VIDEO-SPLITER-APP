/* Video Splitter — real working web client (no simulated processing). */
(() => {
  const $ = (sel, root = document) => root.querySelector(sel);
  const $$ = (sel, root = document) => [...root.querySelectorAll(sel)];
  const RING = 320.44;

  const state = {
    step: 1,
    jobId: null,
    meta: null,
    keyframes: [],
    localUrl: null,
    plan: 'duration',
    seconds: 60,
    equalParts: 3,
    trimStart: 0,
    trimEnd: 15,
    mode: 'fast',
    status: null,
    pollTimer: null,
    canShareFiles: typeof navigator !== 'undefined' && typeof navigator.share === 'function'
      && typeof navigator.canShare === 'function' && typeof File !== 'undefined',
  };

  const fmt = (sec) => {
    const s = Math.max(0, Math.round(Number(sec) || 0));
    const h = Math.floor(s / 3600);
    const m = Math.floor((s % 3600) / 60);
    const r = s % 60;
    return h > 0
      ? `${h}:${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`
      : `${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`;
  };
  const bytes = (n) => {
    if (!n) return '0 B';
    const u = ['B', 'KB', 'MB', 'GB'];
    let i = 0; let v = n;
    while (v >= 1000 && i < u.length - 1) { v /= 1000; i += 1; }
    return `${v.toFixed(1)} ${u[i]}`;
  };
  const esc = (text) => String(text ?? '').replace(/[&<>"']/g,
    (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  function showError(message, retryExact = false) {
    $('#error-text').textContent = message || 'Something went wrong.';
    $('#error-banner').classList.remove('hidden');
    $('#error-retry-exact').classList.toggle('hidden', !retryExact);
  }
  function clearError() {
    $('#error-banner').classList.add('hidden');
    $('#error-retry-exact').classList.add('hidden');
  }

  function gotoStep(step) {
    if (step > 1 && !state.jobId) { showError('Choose a video first.'); return; }
    if (step >= 3 && !state.status) { showError('Start an export first.'); return; }
    state.step = step;
    for (let i = 1; i <= 4; i += 1) {
      $(`#panel-${i}`).classList.toggle('hidden', i !== step);
      const btn = $(`.step[data-goto="${i}"]`);
      btn.classList.toggle('active', i === step);
      btn.classList.toggle('done', i < step);
    }
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  async function api(path, options = {}) {
    const res = await fetch(path, options);
    let data;
    try { data = await res.json(); } catch { data = { error: `Server returned ${res.status}` }; }
    if (!res.ok) throw new Error(data.error || `Request failed (${res.status})`);
    return data;
  }

  function previousKeyframe(target) {
    if (target <= 0 || !state.keyframes.length) return 0;
    let prev = 0;
    for (const kf of state.keyframes) {
      if (kf <= target + 0.001) prev = kf; else break;
    }
    return prev;
  }

  function computePlan() {
    const duration = state.meta.durationSec;
    let ranges = [];
    let hardLimit = null;
    if (state.plan === 'duration') {
      const sec = Number(state.seconds);
      if (!(sec >= 1 && sec <= duration)) {
        throw new Error(`Part duration must be between 1s and ${fmt(duration)}.`);
      }
      for (let start = 0; start < duration - 0.01; start += sec) {
        ranges.push([start, Math.min(start + sec, duration)]);
      }
      hardLimit = sec;
    } else if (state.plan === 'equal') {
      const n = Math.max(2, Math.min(20, state.equalParts));
      for (let i = 0; i < n; i += 1) ranges.push([duration * i / n, duration * (i + 1) / n]);
    } else {
      const start = Number(state.trimStart);
      const end = Number(state.trimEnd);
      if (!(start >= 0 && end > start && end <= duration + 0.01)) {
        throw new Error(`Trim range must fit inside 0 – ${fmt(duration)}.`);
      }
      ranges.push([start, Math.min(end, duration)]);
    }

    return ranges.map(([start, end], i) => {
      const limit = hardLimit === null ? end - start : Math.min(end - start, hardLimit);
      let effectiveStart = start;
      let effectiveEnd = end;
      let warning = null;
      if (state.mode === 'fast' && start > 0) {
        const kf = previousKeyframe(start);
        if (kf < start - 0.001) warning = `Fast starts at keyframe ${kf.toFixed(2)}s instead of ${start.toFixed(2)}s.`;
        effectiveStart = kf;
        effectiveEnd = Math.min(end, effectiveStart + limit);
        if (effectiveEnd < end - 0.001) warning = (warning ? `${warning} ` : '') + `End capped at ${effectiveEnd.toFixed(2)}s for the hard maximum.`;
      }
      return {
        index: i + 1, start, end, effectiveStart, effectiveEnd,
        maxDurationSec: state.mode === 'fast' && start > 0
          ? Math.min(limit, effectiveEnd - effectiveStart) : limit,
        warning,
      };
    });
  }

  function renderPlanned() {
    let parts;
    try { parts = computePlan(); }
    catch (err) { $('#planned-list').innerHTML = ''; $('#planned-count').textContent = '0'; $('#plan-summary').textContent = err.message; return; }
    $('#planned-count').textContent = String(parts.length);
    $('#plan-summary').textContent = `${state.mode.toUpperCase()} · hard limit ${parts[0].maxDurationSec.toFixed(2)}s`;
    const shown = parts.slice(0, 25);
    $('#planned-list').innerHTML = shown.map((p) => `
      <div class="part-row">
        <span class="num">${p.index}</span>
        <strong>Part ${p.index}</strong>
        <span class="rng">${fmt(p.start)} – ${fmt(p.end)} · ≤ ${p.maxDurationSec.toFixed(2)}s</span>
        ${p.warning ? `<span class="warn"><svg><use href="#i-warn"/></svg>${esc(p.warning)}</span>` : ''}
      </div>`).join('') + (parts.length > shown.length
        ? `<p class="muted">+ ${parts.length - shown.length} more part(s) will be planned identically.</p>` : '');
  }

  function uploadFile(file) {
    clearError();
    if (!file) return;
    if (state.localUrl) URL.revokeObjectURL(state.localUrl);
    state.localUrl = URL.createObjectURL(file);
    $('#upload-box').classList.remove('hidden');
    $('#upload-label').textContent = `Uploading ${file.name}…`;
    $('#upload-bar').style.width = '0%';
    $('#upload-pct').textContent = '0%';
    $('#source-card').classList.add('hidden');

    const form = new FormData();
    form.append('file', file);
    const xhr = new XMLHttpRequest();
    xhr.open('POST', '/api/probe');
    xhr.upload.onprogress = (e) => {
      if (e.lengthComputable) {
        const pct = Math.round((e.loaded / e.total) * 100);
        $('#upload-bar').style.width = `${pct}%`;
        $('#upload-pct').textContent = `${pct}%`;
        $('#upload-label').textContent = pct < 100 ? `Uploading ${file.name}…` : 'Probing video with ffmpeg…';
      }
    };
    xhr.onload = () => {
      $('#upload-box').classList.add('hidden');
      let data;
      try { data = JSON.parse(xhr.responseText); } catch { data = { error: 'Invalid server response' }; }
      if (xhr.status !== 200) { showError(data.error || 'Could not read this video.'); return; }
      state.jobId = data.jobId;
      state.meta = data.metadata;
      state.keyframes = data.keyframes || [];
      state.status = null;
      state.trimStart = 0;
      state.trimEnd = Math.min(15, state.meta.durationSec);
      $('#trim-start').value = '0';
      $('#trim-end').value = String(state.trimEnd);
      $('#source-name').textContent = state.meta.fileName;
      $('#source-player').src = state.localUrl;
      $('#source-meta').innerHTML = [
        ['Duration', fmt(state.meta.durationSec)],
        ['Resolution', `${state.meta.width} × ${state.meta.height}`],
        ['File size', bytes(state.meta.sizeBytes)],
        ['Video codec', state.meta.videoCodec],
        ['Audio', state.meta.audioCodec ? `${state.meta.audioCodec} (${state.meta.hasAudio ? 'present' : 'none'})` : 'No audio track'],
        ['Rotation', `${state.meta.rotation}°`],
        ['Keyframes found', String(state.keyframes.length)],
        ['Source', 'Read-only'],
      ].map(([label, value]) => `<div class="meta-item"><small>${esc(label)}</small><strong>${esc(value)}</strong></div>`).join('');
      $('#source-card').classList.remove('hidden');
      renderPlanned();
    };
    xhr.onerror = () => { $('#upload-box').classList.add('hidden'); showError('Connection failed while uploading.'); };
    xhr.send(form);
  }

  function payloadForSplit(onlyIndexes = null) {
    const payload = { jobId: state.jobId, mode: state.mode, plan: state.plan };
    if (state.plan === 'duration') payload.seconds = state.seconds;
    if (state.plan === 'equal') payload.parts = state.equalParts;
    if (state.plan === 'trim') { payload.trimStart = Number(state.trimStart); payload.trimEnd = Number(state.trimEnd); }
    if (onlyIndexes) payload.onlyIndexes = onlyIndexes;
    return payload;
  }

  async function startSplit(onlyIndexes = null) {
    clearError();
    try { computePlan(); } catch (err) { showError(err.message); return; }
    if (state.pollTimer) { clearTimeout(state.pollTimer); state.pollTimer = null; }
    try {
      const status = await api('/api/split', {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payloadForSplit(onlyIndexes)),
      });
      state.status = status;
      gotoStep(3);
      renderExport(status);
      if (status.phase === 'running') poll();
    } catch (err) {
      showError(err.message, state.mode === 'fast');
    }
  }

  function renderExport(status) {
    const pct = Math.round((status.progress || 0) * 100);
    $('#ring-pct').textContent = `${pct}%`;
    $('#ring-arc').setAttribute('stroke-dashoffset', String(RING * (1 - pct / 100)));
    $('#export-bar').style.width = `${pct}%`;
    $('#export-message').textContent = status.message || 'Processing…';
    $('#export-sub').textContent = state.mode === 'fast'
      ? 'Fast stream copy · validating every closed file'
      : 'Exact H.264/AAC re-encode · validating every closed file';
    $('#export-parts').innerHTML = (status.parts || []).map((p) => {
      const cls = p.status === 'done' ? 'done' : p.status === 'running' ? 'running' : p.status === 'failed' ? 'failed' : '';
      const icon = p.status === 'done' ? '<svg><use href="#i-check"/></svg>' : '';
      const label = p.status === 'done' ? 'Validated' : p.status === 'running' ? 'In progress'
        : p.status === 'failed' ? 'Failed' : p.status === 'cancelled' ? 'Cancelled' : 'Waiting';
      return `<div class="exp-row ${cls}"><span class="exp-dot">${icon}</span>
        <div><span>Part ${p.index} — ${label}</span>${p.error ? `<span class="err">${esc(p.error)}</span>` : ''}</div>
      </div>`;
    }).join('');
    $('#cancel-export').classList.toggle('hidden', status.phase !== 'running');
  }

  function poll() {
    state.pollTimer = setTimeout(async () => {
      if (!state.jobId) return;
      try {
        const status = await api(`/api/status/${state.jobId}`);
        state.status = status;
        renderExport(status);
        if (status.phase === 'running') { poll(); return; }
        state.pollTimer = null;
        const failed = (status.parts || []).filter((p) => p.status === 'failed');
        if (status.phase === 'failed' || failed.length) {
          const first = failed[0];
          showError(first?.error || status.error || 'Some parts failed validation.',
            state.mode === 'fast' && failed.length > 0);
        } else {
          clearError();
        }
        gotoStep(4);
        renderResults(status);
      } catch (err) {
        state.pollTimer = null;
        showError(err.message);
      }
    }, 400);
  }

  async function sharePart(part, button) {
    if (!state.canShareFiles) { showError('Direct sharing is not supported in this browser — use Download and share from your device.'); return; }
    try {
      const res = await fetch(part.downloadUrl);
      const blob = await res.blob();
      const file = new File([blob], part.fileName, { type: 'video/mp4' });
      if (!navigator.canShare({ files: [file] })) throw new Error('This browser cannot share video files.');
      await navigator.share({ files: [file], title: part.fileName });
    } catch (err) {
      if (err.name !== 'AbortError') showError(err.message);
    }
  }

  function renderResults(status) {
    const parts = status.parts || [];
    const done = parts.filter((p) => p.status === 'done');
    const failed = parts.filter((p) => p.status === 'failed');
    $('#results-title').textContent = status.phase === 'cancelled' ? 'Canceled Safely'
      : failed.length ? 'Partial Export' : 'Split Completed!';
    $('#results-sub').textContent = status.message || `${done.length} validated part(s) ready.`;
    $('#zip-btn').classList.toggle('hidden', done.length === 0);
    if (done.length) $('#zip-btn').setAttribute('href', `/api/zip/${state.jobId}`);

    $('#results-list').innerHTML = parts.map((p) => `
      <div class="result-card">
        <div class="result-top">
          <div class="result-title"><strong>${esc(p.fileName)}</strong>
            <small>${fmt(p.startSec)} – ${fmt(p.endSec)} · ${p.durationSec != null ? `${p.durationSec.toFixed(2)}s` : '—'} · ${p.sizeBytes != null ? bytes(p.sizeBytes) : '—'} · ${state.mode.toUpperCase()}</small></div>
          <div class="result-btns">
            ${p.status === 'done' ? `
              <button class="btn btn-ghost" type="button" data-preview="${p.index}">Play</button>
              <button class="btn btn-ghost" type="button" data-share="${p.index}"><svg><use href="#i-share"/></svg> Share</button>
              <a class="btn btn-primary" href="${esc(p.downloadUrl)}" download="${esc(p.fileName)}"><svg><use href="#i-download"/></svg> Download</a>
            ` : `<span class="tag ${p.status === 'failed' ? 'blue' : 'purple'}">${esc(p.status)}</span>`}
          </div>
        </div>
        ${p.warning ? `<div class="result-warn"><svg><use href="#i-warn"/></svg> ${esc(p.warning)}</div>` : ''}
        ${p.error ? `<div class="result-err">${esc(p.error)}</div>` : ''}
        <div class="result-video hidden" id="preview-${p.index}"></div>
      </div>`).join('');
  }

  // ---- events ----
  $$('[data-goto]').forEach((btn) => btn.addEventListener('click', () => gotoStep(Number(btn.dataset.goto))));
  $('#choose-btn').addEventListener('click', (e) => { e.stopPropagation(); $('#file-input').click(); });
  $('#dropzone').addEventListener('click', () => $('#file-input').click());
  $('#dropzone').addEventListener('keydown', (e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); $('#file-input').click(); } });
  $('#file-input').addEventListener('change', (e) => uploadFile(e.target.files?.[0]));
  ['dragenter', 'dragover'].forEach((ev) => $('#dropzone').addEventListener(ev, (e) => { e.preventDefault(); $('#dropzone').classList.add('drag'); }));
  ['dragleave', 'drop'].forEach((ev) => $('#dropzone').addEventListener(ev, (e) => { e.preventDefault(); $('#dropzone').classList.remove('drag'); }));
  $('#dropzone').addEventListener('drop', (e) => uploadFile(e.dataTransfer?.files?.[0]));

  $$('[data-plan]').forEach((btn) => btn.addEventListener('click', () => {
    state.plan = btn.dataset.plan;
    $$('[data-plan]').forEach((el) => el.classList.toggle('active', el === btn));
    $('#config-duration').classList.toggle('hidden', state.plan !== 'duration');
    $('#config-equal').classList.toggle('hidden', state.plan !== 'equal');
    $('#config-trim').classList.toggle('hidden', state.plan !== 'trim');
    renderPlanned();
  }));
  $$('[data-seconds]').forEach((btn) => btn.addEventListener('click', () => {
    state.seconds = Number(btn.dataset.seconds);
    $('#custom-seconds').value = String(state.seconds);
    $$('[data-seconds]').forEach((el) => el.classList.toggle('active', el === btn));
    renderPlanned();
  }));
  $('#custom-seconds').addEventListener('input', (e) => {
    state.seconds = Number(e.target.value);
    $$('[data-seconds]').forEach((el) => el.classList.toggle('active', Number(el.dataset.seconds) === state.seconds));
    renderPlanned();
  });
  $('#parts-minus').addEventListener('click', () => { state.equalParts = Math.max(2, state.equalParts - 1); $('#parts-label').textContent = `${state.equalParts} Parts`; renderPlanned(); });
  $('#parts-plus').addEventListener('click', () => { state.equalParts = Math.min(20, state.equalParts + 1); $('#parts-label').textContent = `${state.equalParts} Parts`; renderPlanned(); });
  $('#trim-start').addEventListener('input', (e) => { state.trimStart = Number(e.target.value); renderPlanned(); });
  $('#trim-end').addEventListener('input', (e) => { state.trimEnd = Number(e.target.value); renderPlanned(); });
  $$('[data-mode]').forEach((btn) => btn.addEventListener('click', () => {
    state.mode = btn.dataset.mode;
    $$('[data-mode]').forEach((el) => el.classList.toggle('active', el === btn));
    renderPlanned();
  }));

  $('#start-export').addEventListener('click', () => startSplit());
  $('#cancel-export').addEventListener('click', async () => {
    try { await api(`/api/cancel/${state.jobId}`, { method: 'POST' }); }
    catch (err) { showError(err.message); }
  });
  $('#error-retry-exact').addEventListener('click', () => {
    const failed = (state.status?.parts || []).filter((p) => p.status === 'failed').map((p) => p.index);
    state.mode = 'exact';
    $$('[data-mode]').forEach((el) => el.classList.toggle('active', el.dataset.mode === 'exact'));
    startSplit(failed.length ? failed : null);
  });

  $('#results-list').addEventListener('click', (e) => {
    const previewBtn = e.target.closest('[data-preview]');
    if (previewBtn) {
      const idx = previewBtn.dataset.preview;
      const box = $(`#preview-${idx}`);
      const part = (state.status?.parts || []).find((p) => p.index === Number(idx));
      const wasHidden = box.classList.contains('hidden');
      $$('.result-video').forEach((el) => { el.classList.add('hidden'); el.innerHTML = ''; });
      if (wasHidden && part?.previewUrl) {
        box.innerHTML = `<video controls playsinline preload="metadata" src="${esc(part.previewUrl)}"></video>`;
        box.classList.remove('hidden');
      }
      return;
    }
    const shareBtn = e.target.closest('[data-share]');
    if (shareBtn) {
      const part = (state.status?.parts || []).find((p) => p.index === Number(shareBtn.dataset.share));
      if (part) sharePart(part, shareBtn);
    }
  });

  async function deleteJob() {
    if (state.pollTimer) { clearTimeout(state.pollTimer); state.pollTimer = null; }
    if (state.jobId) {
      try { await api(`/api/jobs/${state.jobId}`, { method: 'DELETE' }); }
      catch (err) { showError(err.message); return; }
    }
    if (state.localUrl) { URL.revokeObjectURL(state.localUrl); state.localUrl = null; }
    state.jobId = null; state.meta = null; state.status = null; state.keyframes = [];
    $('#source-player').removeAttribute('src');
    $('#source-card').classList.add('hidden');
    clearError();
    gotoStep(1);
  }
  $('#delete-job').addEventListener('click', deleteJob);
  $('#new-video').addEventListener('click', deleteJob);
  $('#change-video').addEventListener('click', () => { $('#file-input').click(); });

  // health
  api('/api/health').then((h) => {
    $('#max-mb').textContent = String(h.maxUploadMB);
    $('#engine-line').textContent = `Engine: ${h.ffmpeg}`;
    $('#health-chip').textContent = h.ok ? 'ffmpeg engine ready' : 'engine unavailable';
    $('#health-chip').classList.toggle('offline', !h.ok);
  }).catch(() => {
    $('#health-chip').textContent = 'engine offline';
    $('#health-chip').classList.add('offline');
  });
})();
