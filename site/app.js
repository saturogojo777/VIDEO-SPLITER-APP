/* Video Splitter — 100% browser-side real video splitting via ffmpeg.wasm.
   No upload, no backend, no third-party API. */
const $ = (sel, root = document) => root.querySelector(sel);
const $$ = (sel, root = document) => [...root.querySelectorAll(sel)];
const RING = 320.44;

const state = {
  step: 1,
  file: null,
  ext: '.mp4',
  inputName: 'input.mp4',
  meta: null,
  localUrl: null,
  plan: 'duration',
  seconds: 60,
  equalParts: 3,
  trimStart: 0,
  trimEnd: 15,
  mode: 'fast',
  planned: [],
  results: [],
  engine: null,
  ffmpegModule: null,
  util: null,
  progress: 0,
  currentPart: 0,
  message: '',
  cancelled: false,
  logs: [],
  active: false,
};

const fmt = (sec) => {
  const s = Math.max(0, Math.round(Number(sec) || 0));
  const h = Math.floor(s / 3600), m = Math.floor((s % 3600) / 60), r = s % 60;
  return h > 0 ? `${h}:${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`
    : `${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`;
};
const bytes = (n) => {
  if (!n) return '0 B';
  const units = ['B', 'KB', 'MB', 'GB'];
  let i = 0, v = n;
  while (v >= 1000 && i < units.length - 1) { v /= 1000; i += 1; }
  return `${v.toFixed(1)} ${units[i]}`;
};
const esc = (t) => String(t ?? '').replace(/[&<>"']/g,
  (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const baseName = (name) => {
  const stem = name.replace(/\\/g, '/').split('/').pop().replace(/\.[^.]+$/, '');
  return (stem.replace(/[^\w\-]+/g, '_').replace(/^_+|_+$/g, '').slice(0, 60) || 'video');
};

function showError(msg, retryExact = false) {
  $('#error-text').textContent = msg || 'Something went wrong.';
  $('#error-banner').classList.remove('hidden');
  $('#error-retry-exact').classList.toggle('hidden', !retryExact);
}
function clearError() {
  $('#error-banner').classList.add('hidden');
  $('#error-retry-exact').classList.add('hidden');
}
function gotoStep(step) {
  if (step > 1 && !state.meta) { showError('Choose a video first.'); return; }
  if (step >= 3 && !state.results.length && !state.active) { showError('Start an export first.'); return; }
  state.step = step;
  for (let i = 1; i <= 4; i += 1) {
    $(`#panel-${i}`).classList.toggle('hidden', i !== step);
    const btn = $(`.step[data-goto="${i}"]`);
    btn.classList.toggle('active', i === step);
    btn.classList.toggle('done', i < step);
  }
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

/** Parses ffmpeg's final output `time=HH:MM:SS.xx` (not the input Duration banner). */
function parseOutputTimeFromLogs(logs) {
  let value = null;
  for (const line of logs) {
    const m = /(?:Lsize|size)=.*?time=(\d+):(\d+):(\d+(?:\.\d+)?)/.exec(line);
    if (m) value = Number(m[1]) * 3600 + Number(m[2]) * 60 + Number(m[3]);
  }
  return value;
}

function probeBlobDuration(url) {
  return new Promise((resolve) => {
    const video = document.createElement('video');
    video.preload = 'metadata';
    video.onloadedmetadata = () => {
      const duration = Number.isFinite(video.duration) ? video.duration : null;
      const width = video.videoWidth || 0;
      const height = video.videoHeight || 0;
      video.removeAttribute('src');
      video.load();
      resolve({ duration, width, height });
    };
    video.onerror = () => resolve({ duration: null, width: 0, height: 0 });
    video.src = url;
  });
}

async function probeFile(file) {
  if (state.localUrl) URL.revokeObjectURL(state.localUrl);
  state.localUrl = URL.createObjectURL(file);
  const info = await probeBlobDuration(state.localUrl);
  if (!info.duration || info.duration <= 0) {
    throw new Error('Could not read this video. Try an MP4, MOV, MKV or WebM file.');
  }
  state.file = file;
  state.ext = (file.name.match(/\.[a-z0-9]+$/i) || ['.mp4'])[0].toLowerCase();
  state.inputName = 'input' + state.ext;
  state.meta = {
    fileName: file.name,
    durationSec: info.duration,
    width: info.width,
    height: info.height,
    sizeBytes: file.size,
  };
  state.trimStart = 0;
  state.trimEnd = Math.min(15, info.duration);
  $('#trim-start').value = '0';
  $('#trim-end').value = String(Number(state.trimEnd.toFixed(2)));
  $('#source-name').textContent = file.name;
  $('#source-player').src = state.localUrl;
  $('#source-meta').innerHTML = [
    ['Duration', fmt(info.duration)],
    ['Resolution', info.width ? `${info.width} × ${info.height}` : 'Detected on export'],
    ['File size', bytes(file.size)],
    ['Video / Audio', 'Decoded by ffmpeg.wasm'],
    ['Processing', '100% in your browser'],
    ['Upload', 'None — stays on device'],
  ].map(([k, v]) => `<div class="meta-item"><small>${esc(k)}</small><strong>${esc(v)}</strong></div>`).join('');
  $('#source-card').classList.remove('hidden');
  renderPlanned();
}

async function loadEngine() {
  if (state.engine) return state.engine;
  $('#health-chip').textContent = 'loading ffmpeg.wasm…';
  $('#upload-box').classList.remove('hidden');
  $('#upload-label').textContent = 'Loading ffmpeg.wasm engine (first load ~31 MB)…';
  $('#upload-bar').style.width = '12%';
  $('#upload-pct').textContent = '12%';
  const { FFmpeg } = await import('./vendor/ffmpeg/index.js');
  const util = await import('./vendor/ffmpeg/utils.js');
  state.util = util;
  const ffmpeg = new FFmpeg();
  ffmpeg.on('progress', ({ progress }) => {
    if (!state.active) return;
    const total = Math.max(1, state.planned.length);
    const frac = Math.max(0, Math.min(1, progress || 0));
    state.progress = Math.min(0.99, (state.currentPart - 1 + frac) / total);
    renderExport();
  });
  ffmpeg.on('log', ({ message }) => {
    state.logs.push(message);
    if (state.logs.length > 250) state.logs.shift();
  });
  // Absolute same-origin URLs: the ESM core is loaded by import() inside the
  // module worker, and its _locateFile() uses the absolute wasmURL directly.
  const coreURL = new URL('./vendor/core/ffmpeg-core.js', document.baseURI).href;
  const wasmURL = new URL('./vendor/core/ffmpeg-core.wasm', document.baseURI).href;
  $('#upload-bar').style.width = '72%';
  $('#upload-pct').textContent = '72%';
  try {
    await ffmpeg.load({ coreURL, wasmURL });
  } catch (err) {
    throw new Error(`Could not load ffmpeg.wasm (${err.message || err}). Reload and try again.`);
  }
  $('#upload-box').classList.add('hidden');
  $('#health-chip').textContent = 'ffmpeg.wasm ready · 100% offline';
  state.engine = ffmpeg;
  return ffmpeg;
}

function computePlan() {
  const duration = state.meta.durationSec;
  let ranges = [], hardLimit = null;
  if (state.plan === 'duration') {
    const sec = Number(state.seconds);
    if (!(sec >= 1 && sec <= duration)) throw new Error(`Part duration must be between 1s and ${fmt(duration)}.`);
    for (let start = 0; start < duration - 0.01; start += sec) ranges.push([start, Math.min(start + sec, duration)]);
    hardLimit = sec;
  } else if (state.plan === 'equal') {
    const n = Math.max(2, Math.min(20, state.equalParts));
    for (let i = 0; i < n; i += 1) ranges.push([duration * i / n, duration * (i + 1) / n]);
  } else {
    const start = Number(state.trimStart), end = Number(state.trimEnd);
    if (!(start >= 0 && end > start && end <= duration + 0.01)) throw new Error(`Trim range must fit inside 0 – ${fmt(duration)}.`);
    ranges.push([start, Math.min(end, duration)]);
  }
  return ranges.map(([start, end], i) => {
    const limit = hardLimit === null ? end - start : Math.min(end - start, hardLimit);
    const warning = state.mode === 'fast' && start > 0
      ? 'Fast starts at the previous keyframe, so this part may begin earlier; closed-file duration is still validated.'
      : null;
    return { index: i + 1, start, end, maxDurationSec: limit, warning };
  });
}

function renderPlanned() {
  let parts;
  try { parts = computePlan(); }
  catch (err) {
    state.planned = [];
    $('#planned-list').innerHTML = '';
    $('#planned-count').textContent = '0';
    $('#plan-summary').textContent = err.message;
    return;
  }
  state.planned = parts;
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

function renderExport() {
  const pct = Math.round(state.progress * 100);
  $('#ring-pct').textContent = `${pct}%`;
  $('#ring-arc').setAttribute('stroke-dashoffset', String(RING * (1 - pct / 100)));
  $('#export-bar').style.width = `${pct}%`;
  $('#export-message').textContent = state.message || 'Processing…';
  $('#export-sub').textContent = state.mode === 'fast'
    ? 'Fast stream copy · validating every closed file in your browser'
    : 'Exact H.264/AAC re-encode · validating every closed file in your browser';
  $('#export-parts').innerHTML = state.results.map((p) => {
    const cls = p.status === 'done' ? 'done' : p.status === 'running' ? 'running' : p.status === 'failed' ? 'failed' : '';
    const icon = p.status === 'done' ? '<svg><use href="#i-check"/></svg>' : '';
    const label = p.status === 'done' ? 'Validated' : p.status === 'running' ? 'In progress'
      : p.status === 'failed' ? 'Failed' : p.status === 'cancelled' ? 'Cancelled' : 'Waiting';
    return `<div class="exp-row ${cls}"><span class="exp-dot">${icon}</span>
      <div><span>Part ${p.index} — ${label}</span>${p.error ? `<span class="err">${esc(p.error)}</span>` : ''}</div></div>`;
  }).join('');
  $('#cancel-export').classList.toggle('hidden', !state.active);
}

// Minimal store-only ZIP writer (MP4 is already compressed; no external library needed)
const CRC_TABLE = (() => {
  const table = new Uint32Array(256);
  for (let i = 0; i < 256; i += 1) {
    let c = i;
    for (let k = 0; k < 8; k += 1) c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
    table[i] = c >>> 0;
  }
  return table;
})();
function crc32(data) {
  let c = 0xffffffff;
  for (let i = 0; i < data.length; i += 1) c = CRC_TABLE[(c ^ data[i]) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}
function buildZip(entries) {
  const enc = new TextEncoder();
  const parts = [], central = [];
  let offset = 0;
  for (const { name, data } of entries) {
    const nameBytes = enc.encode(name);
    const crc = crc32(data);
    const local = new Uint8Array(30 + nameBytes.length);
    const lv = new DataView(local.buffer);
    lv.setUint32(0, 0x04034b50, true);
    lv.setUint16(4, 20, true);
    lv.setUint16(8, 0, true); // store
    lv.setUint32(14, crc, true);
    lv.setUint32(18, data.length, true);
    lv.setUint32(22, data.length, true);
    lv.setUint16(26, nameBytes.length, true);
    local.set(nameBytes, 30);
    parts.push(local, data);
    const cd = new Uint8Array(46 + nameBytes.length);
    const cv = new DataView(cd.buffer);
    cv.setUint32(0, 0x02014b50, true);
    cv.setUint16(4, 20, true);
    cv.setUint16(6, 20, true);
    cv.setUint32(16, crc, true);
    cv.setUint32(20, data.length, true);
    cv.setUint32(24, data.length, true);
    cv.setUint16(28, nameBytes.length, true);
    cv.setUint32(42, offset, true);
    cd.set(nameBytes, 46);
    central.push(cd);
    offset += local.length + data.length;
  }
  const cdSize = central.reduce((sum, c) => sum + c.length, 0);
  const eocd = new Uint8Array(22);
  const ev = new DataView(eocd.buffer);
  ev.setUint32(0, 0x06054b50, true);
  ev.setUint16(8, entries.length, true);
  ev.setUint16(10, entries.length, true);
  ev.setUint32(12, cdSize, true);
  ev.setUint32(16, offset, true);
  return new Blob([...parts, ...central, eocd], { type: 'application/zip' });
}

async function exportParts(onlyIndexes = null) {
  clearError();
  try { state.planned = computePlan(); } catch (err) { showError(err.message); return; }
  if (state.active) return;
  state.active = true;
  state.cancelled = false;
  state.progress = 0;
  state.message = 'Loading engine…';
  const targets = onlyIndexes
    ? state.planned.filter((p) => onlyIndexes.includes(p.index))
    : state.planned;
  const existing = onlyIndexes ? state.results : [];
  state.results = state.planned.map((p) => {
    const prev = existing.find((r) => r.index === p.index);
    return prev || { index: p.index, status: 'pending', fileName: fileNameFor(p.index), warning: p.warning };
  });
  gotoStep(3);
  renderExport();

  try {
    const ffmpeg = await loadEngine();
    state.message = 'Loading video into ffmpeg.wasm…';
    renderExport();
    await ffmpeg.writeFile(state.inputName, await state.util.fetchFile(state.file));

    for (let i = 0; i < targets.length; i += 1) {
      if (state.cancelled) break;
      const part = targets[i];
      state.currentPart = i + 1;
      state.message = `${state.mode === 'fast' ? 'Fast copy' : 'Exact re-encode'} · Part ${part.index}`;
      const row = state.results.find((r) => r.index === part.index);
      row.status = 'running';
      row.error = null;
      renderExport();
      state.logs = [];
      const outName = row.fileName;
      const duration = Math.max(0.1, part.end - part.start);
      const args = ['-hide_banner', '-loglevel', 'info', '-y'];
      if (part.start > 0) args.push('-ss', part.start.toFixed(3));
      args.push('-i', state.inputName, '-t', duration.toFixed(3));
      if (state.mode === 'fast') {
        args.push('-c', 'copy', '-shortest', '-movflags', '+faststart', outName);
      } else {
        args[args.indexOf('-t') + 1] = Math.max(0.1, duration - 0.04).toFixed(3);
        args.push('-c:v', 'libx264', '-preset', 'ultrafast', '-crf', '22',
          '-pix_fmt', 'yuv420p', '-c:a', 'aac', '-b:a', '128k',
          '-movflags', '+faststart', '-avoid_negative_ts', 'make_zero', outName);
      }
      try {
        const code = await ffmpeg.exec(args);
        if (state.cancelled) throw new Error('__cancelled__');
        if (code !== 0) {
          throw new Error(state.logs.slice(-3).join(' | ').slice(0, 350) || `ffmpeg exited with code ${code}`);
        }
        const data = await ffmpeg.readFile(outName);
        await ffmpeg.deleteFile(outName);
        const blob = new Blob([data], { type: 'video/mp4' });
        const url = URL.createObjectURL(blob);
        const observed = await probeBlobDuration(url);
        const logged = parseOutputTimeFromLogs(state.logs);
        const measured = Math.max(observed.duration || 0, logged || 0);
        if (!measured) throw new Error('The closed file has no readable video duration.');
        if (measured > part.maxDurationSec + 0.05) {
          URL.revokeObjectURL(url);
          throw new Error(`Closed-file validation rejected Part ${part.index}: ${measured.toFixed(2)}s exceeds the ${part.maxDurationSec.toFixed(2)}s hard limit.`
            + (state.mode === 'fast' ? ' Try Exact re-encode.' : ''));
        }
        Object.assign(row, {
          status: 'done', url, blob, durationSec: measured, sizeBytes: blob.size,
          warning: part.warning, error: null,
        });
      } catch (err) {
        await ffmpeg.deleteFile(outName).catch(() => {});
        row.status = state.cancelled ? 'cancelled' : 'failed';
        row.error = state.cancelled ? null : (err.message === '__cancelled__' ? 'Export cancelled' : err.message);
        if (state.cancelled) break;
      }
      state.progress = (i + 1) / targets.length;
      renderExport();
    }
    await ffmpeg.deleteFile(state.inputName).catch(() => {});
  } catch (err) {
    showError(err.message || 'Engine failed to load. Check WebAssembly support in this browser.');
  } finally {
    state.active = false;
    state.progress = state.cancelled ? state.progress : 1;
    state.message = state.cancelled ? 'Canceled safely · validated parts kept'
      : `${state.results.filter((r) => r.status === 'done').length} part(s) validated and ready`;
    renderExport();
    const failed = state.results.filter((r) => r.status === 'failed');
    if (failed.length) showError(failed[0].error, state.mode === 'fast');
    else clearError();
    renderResults();
    gotoStep(4);
  }
}

function fileNameFor(index) {
  const base = baseName(state.meta?.fileName || 'video');
  return state.plan === 'trim' ? `${base}_trim.mp4` : `${base}_part_${String(index).padStart(2, '0')}.mp4`;
}

async function sharePart(part) {
  if (typeof navigator.share !== 'function' || typeof navigator.canShare !== 'function') {
    showError('Direct sharing is not supported in this browser — use Download and share from your device.');
    return;
  }
  try {
    const file = new File([part.blob], part.fileName, { type: 'video/mp4' });
    if (!navigator.canShare({ files: [file] })) throw new Error('This browser cannot share video files.');
    await navigator.share({ files: [file], title: part.fileName });
  } catch (err) {
    if (err.name !== 'AbortError') showError(err.message);
  }
}

function renderResults() {
  const done = state.results.filter((r) => r.status === 'done');
  const failed = state.results.filter((r) => r.status === 'failed');
  $('#results-title').textContent = state.cancelled ? 'Canceled Safely'
    : failed.length ? 'Partial Export' : 'Split Completed!';
  $('#results-sub').textContent = state.message;
  $('#zip-btn').classList.toggle('hidden', done.length === 0);
  $('#results-list').innerHTML = state.planned.map((p) => {
    const r = state.results.find((x) => x.index === p.index) || { status: 'pending' };
    return `<div class="result-card">
      <div class="result-top">
        <div class="result-title"><strong>${esc(r.fileName || fileNameFor(p.index))}</strong>
          <small>${fmt(p.start)} – ${fmt(p.end)} · ${r.durationSec != null ? `${r.durationSec.toFixed(2)}s` : '—'} · ${r.sizeBytes != null ? bytes(r.sizeBytes) : '—'} · ${state.mode.toUpperCase()}</small></div>
        <div class="result-btns">
          ${r.status === 'done' ? `
            <button class="btn btn-ghost" type="button" data-preview="${p.index}">Play</button>
            <button class="btn btn-ghost" type="button" data-share="${p.index}"><svg><use href="#i-share"/></svg> Share</button>
            <a class="btn btn-primary" href="${esc(r.url)}" download="${esc(r.fileName)}"><svg><use href="#i-download"/></svg> Download</a>
          ` : `<span class="tag ${r.status === 'failed' ? 'blue' : 'purple'}">${esc(r.status)}</span>`}
        </div>
      </div>
      ${r.warning ? `<div class="result-warn"><svg><use href="#i-warn"/></svg> ${esc(r.warning)}</div>` : ''}
      ${r.error ? `<div class="result-err">${esc(r.error)}</div>` : ''}
      <div class="result-video hidden" id="preview-${p.index}"></div>
    </div>`;
  }).join('');
}

function clearFiles() {
  if (state.active) {
    state.cancelled = true;
    if (state.engine) state.engine.terminate();
    state.engine = null;
  }
  for (const r of state.results) if (r.url) URL.revokeObjectURL(r.url);
  if (state.localUrl) URL.revokeObjectURL(state.localUrl);
  state.file = null;
  state.meta = null;
  state.planned = [];
  state.results = [];
  state.localUrl = null;
  state.progress = 0;
  $('#source-player').removeAttribute('src');
  $('#source-card').classList.add('hidden');
  clearError();
  gotoStep(1);
}

// ---- events ----
$$('[data-goto]').forEach((btn) => btn.addEventListener('click', () => gotoStep(Number(btn.dataset.goto))));
$('#choose-btn').addEventListener('click', (e) => { e.stopPropagation(); $('#file-input').click(); });
$('#dropzone').addEventListener('click', () => $('#file-input').click());
$('#dropzone').addEventListener('keydown', (e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); $('#file-input').click(); } });
$('#file-input').addEventListener('change', async (e) => {
  clearError();
  const file = e.target.files?.[0];
  if (!file) return;
  $('#upload-box').classList.remove('hidden');
  $('#upload-label').textContent = `Reading ${file.name}…`;
  $('#upload-bar').style.width = '35%';
  $('#upload-pct').textContent = '35%';
  try { await probeFile(file); }
  catch (err) { showError(err.message); }
  finally { $('#upload-box').classList.add('hidden'); }
});
['dragenter', 'dragover'].forEach((ev) => $('#dropzone').addEventListener(ev, (e) => { e.preventDefault(); $('#dropzone').classList.add('drag'); }));
['dragleave', 'drop'].forEach((ev) => $('#dropzone').addEventListener(ev, (e) => { e.preventDefault(); $('#dropzone').classList.remove('drag'); }));
$('#dropzone').addEventListener('drop', async (e) => {
  const file = e.dataTransfer?.files?.[0];
  if (!file) return;
  $('#upload-box').classList.remove('hidden');
  $('#upload-label').textContent = `Reading ${file.name}…`;
  try { await probeFile(file); } catch (err) { showError(err.message); }
  finally { $('#upload-box').classList.add('hidden'); }
});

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
$('#start-export').addEventListener('click', () => exportParts());
$('#cancel-export').addEventListener('click', () => {
  state.cancelled = true;
  if (state.engine) state.engine.terminate();
  state.engine = null;
  state.active = false;
  state.message = 'Canceled safely · validated parts kept';
  state.results.filter((r) => r.status === 'running').forEach((r) => { r.status = 'cancelled'; });
  renderExport();
  renderResults();
  gotoStep(4);
});
$('#error-retry-exact').addEventListener('click', () => {
  const failed = state.results.filter((r) => r.status === 'failed').map((r) => r.index);
  state.mode = 'exact';
  $$('[data-mode]').forEach((el) => el.classList.toggle('active', el.dataset.mode === 'exact'));
  exportParts(failed.length ? failed : null);
});
$('#zip-btn').addEventListener('click', async (e) => {
  e.preventDefault();
  const done = state.results.filter((r) => r.status === 'done' && r.blob);
  if (!done.length) return;
  const zip = buildZip(await Promise.all(done.map(async (r) => ({
    name: r.fileName, data: new Uint8Array(await r.blob.arrayBuffer()),
  }))));
  const link = document.createElement('a');
  link.href = URL.createObjectURL(zip);
  link.download = `${baseName(state.meta.fileName)}_parts.zip`;
  link.click();
  setTimeout(() => URL.revokeObjectURL(link.href), 10000);
});
$('#results-list').addEventListener('click', (e) => {
  const previewBtn = e.target.closest('[data-preview]');
  if (previewBtn) {
    const idx = previewBtn.dataset.preview;
    const box = $(`#preview-${idx}`);
    const part = state.results.find((r) => r.index === Number(idx));
    const wasHidden = box.classList.contains('hidden');
    $$('.result-video').forEach((el) => { el.classList.add('hidden'); el.innerHTML = ''; });
    if (wasHidden && part?.url) {
      box.innerHTML = `<video controls playsinline preload="metadata" src="${esc(part.url)}"></video>`;
      box.classList.remove('hidden');
    }
    return;
  }
  const shareBtn = e.target.closest('[data-share]');
  if (shareBtn) {
    const part = state.results.find((r) => r.index === Number(shareBtn.dataset.share));
    if (part) sharePart(part);
  }
});
$('#delete-job').addEventListener('click', clearFiles);
$('#new-video').addEventListener('click', clearFiles);
$('#change-video').addEventListener('click', () => $('#file-input').click());
