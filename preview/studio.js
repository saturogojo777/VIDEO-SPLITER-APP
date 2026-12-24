(() => {
  'use strict';

  const icon = (name, size = 18) => {
    const attrs = `width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"`;
    const paths = {
      INSTALL: '<path d="M12 4v10m0 0 4-4m-4 4-4-4M5 18h14"/>',
      DOWNLOAD: '<path d="M12 4v10m0 0 4-4m-4 4-4-4M5 18h14"/>',
      BACK: '<path d="m15 18-6-6 6-6"/>',
      CHEVRON: '<path d="m7 9 5 5 5-5"/>',
      PLUS: '<path d="M12 5v14M5 12h14"/>',
      PLUS_CIRCLE: '<circle cx="12" cy="12" r="8.5"/><path d="M12 8v8M8 12h8"/>',
      ARROW: '<path d="M5 12h14m-6-6 6 6-6 6"/>',
      PLAY: '<path d="m9 6 9 6-9 6V6Z" fill="currentColor" stroke="none"/>',
      PAUSE: '<path d="M8 6v12M16 6v12"/>',
      UNDO: '<path d="M9 7 4 12l5 5M4 12h9a6 6 0 0 1 6 6"/>',
      REDO: '<path d="m15 7 5 5-5 5m5-5h-9a6 6 0 0 0-6 6"/>',
      MINUS: '<path d="M5 12h14"/>',
      HOME: '<path d="m4 11 8-7 8 7v8a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1v-8Z"/><path d="M9 20v-6h6v6"/>',
      PROJECTS: '<rect x="4" y="5" width="16" height="14" rx="2"/><path d="M8 5V3h8v2M8 10h8M8 14h5"/>',
      EDIT: '<path d="m4 16-.8 4.8L8 20l10.7-10.7a2.8 2.8 0 0 0-4-4L4 16Z"/><path d="m13.5 6.5 4 4"/>',
      TRIM: '<path d="m6 4 12 16M18 4 6 20"/><circle cx="6" cy="4" r="2"/><circle cx="18" cy="4" r="2"/><circle cx="6" cy="20" r="2"/><circle cx="18" cy="20" r="2"/>',
      AUDIO: '<path d="M4 10v4M8 7v10M12 4v16M16 8v8M20 10v4"/>',
      TEXT: '<path d="M5 6V4h14v2M12 4v16M8 20h8"/>',
      SPEED: '<path d="M4 16a8 8 0 1 1 16 0"/><path d="m12 12 4-4M6 19h12"/>',
      CROP: '<path d="M6 3v13a2 2 0 0 0 2 2h13M3 6h13a2 2 0 0 1 2 2v13"/>',
      FILTER: '<path d="M4 6h16M4 12h16M4 18h16"/><circle cx="9" cy="6" r="2" fill="currentColor"/><circle cx="15" cy="12" r="2" fill="currentColor"/><circle cx="11" cy="18" r="2" fill="currentColor"/>',
      LOCK: '<rect x="5" y="10" width="14" height="10" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3M12 14v2"/>',
      SPARK: '<path d="m12 3 1.3 6.7L20 12l-6.7 1.3L12 20l-1.3-6.7L4 12l6.7-2.3L12 3Z"/>',
      CLOSE: '<path d="m6 6 12 12M18 6 6 18"/>',
      HD: '<rect x="3" y="6" width="18" height="12" rx="2"/><path d="M7 10v4m4-4v4m-4-2h4m3-2h3v4h-3z"/>',
      HAND: '<path d="M7 11V6a1 1 0 0 1 2 0v4m0-2V4a1 1 0 0 1 2 0v4m0 0V3a1 1 0 0 1 2 0v6m0 0V5a1 1 0 0 1 2 0v7l1.5-1.5a1.7 1.7 0 0 1 2.4 2.4l-3.3 3.5A5 5 0 0 1 10 18H8a4 4 0 0 1-4-4v-3a1 1 0 0 1 2 0v1"/>',
      PROFILE: '<circle cx="12" cy="8" r="3"/><path d="M5 20a7 7 0 0 1 14 0"/>',
      CHECK: '<path d="m5 12 4 4L19 6"/>',
      SHARE: '<path d="M14 5h5v5M19 5l-8 8M18 13v5a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"/>',
      DEVICE: '<rect x="6" y="3" width="12" height="18" rx="2"/><path d="M10 18h4"/>'
    };
    return `<svg ${attrs}>${paths[name] || paths.SPARK}</svg>`;
  };

  const frameMarkup = Array.from({ length: 12 }, (_, index) => `<span aria-hidden="true" style="--frame:${index}"></span>`).join('');
  document.body.innerHTML = document.body.innerHTML.replace(/\{\{([A-Z0-9_]+)\}\}/g, (_, name) => name === 'FRAMES' ? frameMarkup : icon(name, name === 'PLAY' ? 15 : 17));

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
  const state = {
    view: 'home',
    projectName: 'Afterglow / city walk',
    duration: 47.2,
    current: 12.8,
    playing: false,
    zoom: 1,
    file: null,
    fileUrl: null,
    installPrompt: null,
    toastTimer: null,
    timer: null,
    dismissedBanner: false
  };

  const homeView = $('#home-view');
  const editorView = $('#editor-view');
  const homeHeader = $('[data-header="home"]');
  const editorHeader = $('[data-header="editor"]');
  const videoPicker = $('#video-picker');
  const sourceVideo = $('#source-video');
  const demoArt = $('#demo-video-art');
  const timelineContent = $('#timeline-content');
  const timelineShell = $('#timeline-shell');
  const sheetRoot = $('#sheet-root');

  function clamp(value, min, max) { return Math.max(min, Math.min(max, value)); }
  function formatTime(value) {
    const safe = Math.max(0, Number(value) || 0);
    const minutes = Math.floor(safe / 60);
    const seconds = Math.floor(safe % 60);
    const tenths = Math.floor((safe % 1) * 10);
    return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}.${tenths}`;
  }
  function escapeHtml(value) { return String(value).replace(/[&<>"']/g, (char) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[char])); }

  function showToast(message) {
    const root = $('#toast-root');
    root.innerHTML = `<div class="toast"><span>${escapeHtml(message)}</span></div>`;
    clearTimeout(state.toastTimer);
    state.toastTimer = setTimeout(() => { root.innerHTML = ''; }, 3200);
  }

  function setView(view) {
    state.view = view;
    const isEditor = view === 'editor';
    homeView.classList.toggle('is-hidden', isEditor);
    editorView.classList.toggle('is-hidden', !isEditor);
    homeHeader.classList.toggle('is-hidden', isEditor);
    editorHeader.classList.toggle('is-hidden', !isEditor);
    document.documentElement.dataset.view = view;
    $$('.bottom-nav-item').forEach((button, index) => button.classList.toggle('active', !isEditor && index === 0));
    if (isEditor) updateEditorText();
    window.scrollTo({ top: 0, behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' });
  }

  function updateEditorText() {
    $('#editor-project-name').textContent = state.projectName;
    $('#source-label').textContent = state.projectName;
    $('#total-time').textContent = formatTime(state.duration);
    $('#current-time').textContent = formatTime(state.current);
    $('#overlay-time').textContent = formatTime(state.current);
    updatePlayButtons();
    updateTimelineScale();
  }

  function updatePlayButtons() {
    const playMarkup = icon(state.playing ? 'PAUSE' : 'PLAY', 16);
    $$('.stage-play, .transport-play').forEach((button) => {
      button.innerHTML = playMarkup;
      button.setAttribute('aria-label', state.playing ? 'Pause preview' : 'Play preview');
    });
  }

  function updateTimelineScale() {
    const percentage = Math.round(state.zoom * 100);
    $('#zoom-label').textContent = `${percentage}%`;
    const baseWidth = window.matchMedia('(min-width: 720px)').matches ? 900 : 690;
    const width = Math.round(baseWidth * state.zoom);
    timelineContent.style.width = `${width}px`;
    timelineContent.style.minWidth = `${width}px`;
  }

  function seekTo(value) {
    state.current = clamp(value, 0, state.duration);
    if (state.file && sourceVideo.readyState >= 1) sourceVideo.currentTime = state.current;
    $('#current-time').textContent = formatTime(state.current);
    $('#overlay-time').textContent = formatTime(state.current);
  }

  function togglePlay() {
    if (state.file) {
      if (sourceVideo.paused) {
        sourceVideo.play().catch(() => showToast('Playback needs a tap on the preview.'));
      } else {
        sourceVideo.pause();
      }
      state.playing = !sourceVideo.paused;
    } else {
      state.playing = !state.playing;
    }
    if (state.playing && !state.file) {
      clearInterval(state.timer);
      state.timer = setInterval(() => {
        if (!state.playing) return;
        seekTo(state.current + 0.1);
        if (state.current >= state.duration) { state.current = 0; seekTo(0); }
      }, 100);
    } else {
      clearInterval(state.timer);
    }
    updatePlayButtons();
  }

  function chooseFile() { videoPicker.click(); }

  function handleFile(file) {
    if (!file) return;
    if (state.fileUrl) URL.revokeObjectURL(state.fileUrl);
    state.file = file;
    state.fileUrl = URL.createObjectURL(file);
    state.projectName = file.name.replace(/\.[^.]+$/, '') || 'Untitled project';
    sourceVideo.src = state.fileUrl;
    sourceVideo.classList.remove('is-hidden');
    demoArt.classList.add('is-hidden');
    sourceVideo.load();
    setView('editor');
    showToast('Local clip loaded for preview. Editing tools remain in design review mode.');
  }

  function openProject(name, duration) {
    state.file = null;
    state.projectName = name;
    state.duration = Number.parseFloat(duration) || 47.2;
    state.current = Math.min(12.8, state.duration / 2);
    state.playing = false;
    sourceVideo.pause();
    sourceVideo.removeAttribute('src');
    sourceVideo.load();
    sourceVideo.classList.add('is-hidden');
    demoArt.classList.remove('is-hidden');
    setView('editor');
  }

  function sheetHeader(title, subtitle) {
    return `<div class="sheet-handle"></div><div class="sheet-header"><div><p class="eyebrow">VYLO STUDIO</p><h2>${title}</h2><p>${subtitle}</p></div><button class="sheet-close" type="button" data-action="close-sheet" aria-label="Close sheet">${icon('CLOSE', 16)}</button></div>`;
  }

  function option(iconName, title, copy, tag = 'Coming after approval') {
    return `<button class="sheet-option" type="button" disabled><span class="sheet-option-icon">${icon(iconName, 16)}</span><span class="sheet-option-copy"><strong>${title}</strong><small>${copy}</small></span><span class="coming-tag">${tag}</span></button>`;
  }

  function sheetMarkup(kind) {
    if (kind === 'edit' || kind === 'trim') {
      return `${sheetHeader('Edit clip', 'A compact action rail for the selected clip.')}
        <div class="sheet-body"><span class="sheet-status"><i></i> Selected · ${escapeHtml(state.projectName)}</span><div class="sheet-option-list">${option('TRIM', 'Trim', 'Drag the glowing handles to keep the moment.')}${option('SPARK', 'Split at playhead', 'Snap a clean cut to the fixed center playhead.')}${option('CLOSE', 'Delete clip', 'Remove the selected clip with undo available.')}</div><div class="sheet-note"><strong>Design intent:</strong> the first editing build will make Trim, Split and Delete real before adding the rest of the tool surface.</div></div>`;
    }
    if (kind === 'audio') {
      return `${sheetHeader('Audio', 'Keep the sound controls close to the timeline.')}
        <div class="sheet-body"><div class="sheet-option-list">${option('AUDIO', 'Add music', 'Choose a local track and place it on the audio lane.')}${option('AUDIO', 'Mute clip', 'Silence the source track without touching the video.')}${option('DOWNLOAD', 'Extract audio', 'Save the source soundtrack as a local audio file.')}</div><div class="sheet-note"><strong>Coming soon:</strong> audio tools are shown for review only. No audio is imported or changed in this design pass.</div></div>`;
    }
    if (kind === 'text') {
      return `${sheetHeader('Text', 'Simple type treatments, designed to stay out of the way.')}
        <div class="sheet-body"><div class="sheet-option-list">${option('TEXT', 'Add title', 'Place a clean text layer at the playhead.')}${option('TEXT', 'Text styles', 'Choose from a small set of VYLO type treatments.')}</div><div class="sheet-note"><strong>Coming soon:</strong> typography and caption editing will follow the core cut workflow.</div></div>`;
    }
    if (kind === 'speed') {
      return `${sheetHeader('Speed', 'Change the pace without losing the moment.')}
        <div class="sheet-body"><div class="ratio-grid"><button class="ratio-choice" type="button" disabled><strong>0.5×</strong><i style="width:22px;height:16px"></i></button><button class="ratio-choice" type="button" disabled><strong>1×</strong><i style="width:31px;height:22px"></i></button><button class="ratio-choice" type="button" disabled><strong>2×</strong><i style="width:42px;height:29px"></i></button></div><div class="sheet-note"><strong>Coming soon:</strong> speed changes will include audio pitch policy and an honest export duration.</div></div>`;
    }
    if (kind === 'crop') {
      return `${sheetHeader('Crop & resize', 'Frame one story for every surface.')}
        <div class="sheet-body"><div class="ratio-grid"><button class="ratio-choice" type="button" disabled><i></i><strong>9:16</strong></button><button class="ratio-choice" type="button" disabled><i></i><strong>1:1</strong></button><button class="ratio-choice" type="button" disabled><i></i><strong>16:9</strong></button></div><div class="sheet-note"><strong>Coming soon:</strong> crop ratios are visible here so the layout can be reviewed before pixel transforms are implemented.</div></div>`;
    }
    if (kind === 'filters') {
      return `${sheetHeader('Filters', 'A restrained set of looks for the final pass.')}
        <div class="sheet-body"><div class="filter-preview-row"><div class="project-thumbnail thumb-afterglow"></div><div class="project-thumbnail thumb-sunday"></div><div class="project-thumbnail thumb-quiet"></div></div><div class="sheet-option-list">${option('FILTER', 'VYLO Neutral', 'Preserve the source character with a softer contrast curve.')}${option('FILTER', 'VYLO Night', 'Cooler shadows and a quiet violet lift.')}</div><div class="sheet-note"><strong>Coming soon:</strong> filter rendering is intentionally not simulated before approval.</div></div>`;
    }
    if (kind === 'export') {
      return `${sheetHeader('Export draft', 'A calm final step with the cost made visible.')}
        <div class="sheet-body"><div class="sheet-option-list">${option('HD', '1080p · recommended', 'Clean detail for social and messaging.')}${option('HD', '4K · source dependent', 'Preserves the source size when available.')}</div><div class="sheet-note"><strong>Export is not wired yet.</strong> After Home and Editor approval, export will be implemented as a real on-device feature with cancel, save and share states.</div><div class="sheet-button-row"><button class="button button-primary" type="button" disabled>Build export flow</button><button class="button" type="button" data-action="close-sheet">Close</button></div></div>`;
    }
    if (kind === 'projects') {
      return `${sheetHeader('Projects', 'Your local work, organized without an account.')}
        <div class="sheet-body"><div class="sheet-option-list">${option('PROJECTS', 'Recent projects', 'The home screen is the first pass at this library.')}${option('DEVICE', 'Local storage', 'A future build will expose safe cleanup and output locations.')}</div><div class="sheet-note"><strong>Design review:</strong> this sheet is a preview of the navigation model, not a project database yet.</div></div>`;
    }
    if (kind === 'profile') {
      return `${sheetHeader('Creator space', 'A private, local-first studio profile.')}
        <div class="sheet-body"><span class="sheet-status"><i></i> No account connected</span><div class="sheet-note"><strong>VYLO stays local by design.</strong> Sync, templates and collaboration are not part of the first build. Your footage is never uploaded by this prototype.</div><div class="sheet-button-row"><button class="button" type="button" data-action="close-sheet">Done</button></div></div>`;
    }
    if (kind === 'install') {
      return `${sheetHeader('Install VYLO', 'Keep the studio one tap away on your phone.')}
        <div class="sheet-body"><div class="install-instructions"><strong>Installable PWA</strong><span>${state.installPrompt ? 'Your browser can install VYLO now. Add it to your home screen for a full-screen editing workspace.' : 'Use your browser menu and choose “Add to Home screen” or “Install app”. The app shell works offline after its first visit.'}</span></div><div class="sheet-button-row">${state.installPrompt ? '<button class="button button-primary" type="button" data-action="accept-install">Install app</button>' : ''}<button class="button" type="button" data-action="close-sheet">Close</button></div></div>`;
    }
    return `${sheetHeader('VYLO Studio', 'Design review surface')}<div class="sheet-body"><div class="sheet-note">This surface is ready for review. Feature implementation begins after approval.</div></div>`;
  }

  function openSheet(kind) {
    sheetRoot.innerHTML = `<div class="sheet-scrim" data-action="scrim-close"><section class="bottom-sheet" role="dialog" aria-modal="true" aria-label="${escapeHtml(kind)} sheet" onclick="event.stopPropagation()">${sheetMarkup(kind)}</section></div>`;
    document.body.classList.add('sheet-open');
  }

  function closeSheet() { sheetRoot.innerHTML = ''; document.body.classList.remove('sheet-open'); }

  function acceptInstall() {
    if (!state.installPrompt) return;
    state.installPrompt.prompt();
    state.installPrompt.userChoice.finally(() => { state.installPrompt = null; closeSheet(); });
  }

  function handleTimelineClick(event) {
    if (event.target.closest('.trim-handle')) return;
    const rect = timelineContent.getBoundingClientRect();
    const x = clamp(event.clientX - rect.left, 0, rect.width);
    seekTo((x / rect.width) * state.duration);
    showToast(`Playhead placed at ${formatTime(state.current)}.`);
  }

  document.addEventListener('click', (event) => {
    const target = event.target.closest('[data-action], [data-sheet], [data-project]');
    if (!target) return;
    const action = target.dataset.action;
    if (target.dataset.project) { openProject(target.dataset.project, target.dataset.duration); return; }
    if (target.dataset.sheet) { openSheet(target.dataset.sheet); return; }
    if (action === 'new-project') { chooseFile(); return; }
    if (action === 'home') { closeSheet(); state.playing = false; clearInterval(state.timer); setView('home'); return; }
    if (action === 'projects') { openSheet('projects'); return; }
    if (action === 'profile') { openSheet('profile'); return; }
    if (action === 'install') { openSheet('install'); return; }
    if (action === 'accept-install') { acceptInstall(); return; }
    if (action === 'close-sheet' || action === 'scrim-close') { closeSheet(); return; }
    if (action === 'toggle-play') { togglePlay(); return; }
    if (action === 'undo' || action === 'redo') { showToast('Undo and redo will be enabled with the first editing feature.'); return; }
    if (action === 'resolution' || action === 'export') { openSheet('export'); return; }
    if (action === 'zoom-in') { state.zoom = clamp(state.zoom + .25, .75, 1.75); updateTimelineScale(); return; }
    if (action === 'zoom-out') { state.zoom = clamp(state.zoom - .25, .75, 1.75); updateTimelineScale(); return; }
    if (action === 'dismiss-banner') { state.dismissedBanner = true; target.closest('.design-review-banner')?.remove(); return; }
  });

  videoPicker.addEventListener('change', (event) => handleFile(event.target.files?.[0]));
  sourceVideo.addEventListener('loadedmetadata', () => {
    if (!Number.isFinite(sourceVideo.duration) || sourceVideo.duration <= 0) return;
    state.duration = sourceVideo.duration;
    state.current = Math.min(12.8, state.duration / 2);
    updateEditorText();
  });
  sourceVideo.addEventListener('timeupdate', () => {
    state.current = sourceVideo.currentTime;
    $('#current-time').textContent = formatTime(state.current);
    $('#overlay-time').textContent = formatTime(state.current);
  });
  sourceVideo.addEventListener('play', () => { state.playing = true; updatePlayButtons(); });
  sourceVideo.addEventListener('pause', () => { state.playing = false; updatePlayButtons(); });
  timelineShell.addEventListener('click', handleTimelineClick);
  window.addEventListener('resize', updateTimelineScale);
  document.addEventListener('keydown', (event) => { if (event.key === 'Escape') closeSheet(); });

  window.addEventListener('beforeinstallprompt', (event) => {
    event.preventDefault();
    state.installPrompt = event;
  });
  window.addEventListener('appinstalled', () => { state.installPrompt = null; showToast('VYLO Studio was added to your home screen.'); });
  if ('serviceWorker' in navigator) navigator.serviceWorker.register('./sw.js').catch(() => {});

  updateEditorText();
  setView('home');
})();
