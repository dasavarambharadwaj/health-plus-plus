(function () {
  const STORE_PICKS = 'healthpp_e2_ui_picks_v1';
  const STORE_THEME = 'healthpp_e2_ui_theme_v1';
  const PAGES = [
    { file: 'index.html', label: 'Hub' },
    { file: '01-today-story-3-3.html', label: '1. Today 3.3' },
    { file: '02-explore-hub.html', label: '2. Explore Hub' },
    { file: '03-sleep-recovery-cardio.html', label: '3. Sleep/Rec/Cardio' },
    { file: '04-workouts-routes-planned.html', label: '4. Workouts/Routes' },
    { file: '05-body-clinical-vault.html', label: '5. Body/Clinical' },
    { file: '06-you-hub-settings.html', label: '6. You Hub' },
    { file: '07-glance-widgets-suite.html', label: '7. Widgets' },
    { file: '08-citation-baseline-components.html', label: '8. Citations/States' }
  ];

  function loadJson(key, fallback) {
    try { return JSON.parse(localStorage.getItem(key) || 'null') || fallback; }
    catch { return fallback; }
  }
  function saveJson(key, val) {
    try { localStorage.setItem(key, JSON.stringify(val)); } catch {}
  }

  const pageId = document.body.dataset.page || '';
  const pageTitle = document.body.dataset.pageTitle || document.title;

  function applyTheme(theme) {
    document.body.dataset.palette = theme.palette || 'default';
    document.body.dataset.mode = theme.mode || 'dark';
    document.querySelectorAll('[data-set-palette]').forEach(b => {
      b.classList.toggle('active', b.dataset.setPalette === (theme.palette || 'default'));
    });
    document.querySelectorAll('[data-set-mode]').forEach(b => {
      b.classList.toggle('active', b.dataset.setMode === (theme.mode || 'dark'));
    });
    saveJson(STORE_THEME, theme);
  }

  function renderStudioBar() {
    const bar = document.getElementById('studio-bar');
    if (!bar) return;
    const navHtml = PAGES.map(p =>
      `<a href="${p.file}" class="${location.pathname.endsWith(p.file) || (p.file === 'index.html' && !PAGES.some(x => location.pathname.endsWith(x.file))) ? 'active' : ''}">${p.label}</a>`
    ).join('');
    bar.innerHTML = `
      <div class="studio-bar-inner">
        <a class="brand-link" href="index.html">
          <span>health ++</span>
          <span class="brand-badge">Epic 2 UX Studio · 5 Variants/Page</span>
        </a>
        <nav class="page-nav" aria-label="Pages">${navHtml}</nav>
        <div class="studio-controls">
          <div class="ctrl-group" role="group" aria-label="Palette">
            <button class="ctrl-btn" data-set-palette="default">M3E</button>
            <button class="ctrl-btn" data-set-palette="sage">Sage</button>
            <button class="ctrl-btn" data-set-palette="ocean">Ocean</button>
            <button class="ctrl-btn" data-set-palette="terracotta">Terra</button>
            <button class="ctrl-btn" data-set-palette="lilac">Lilac</button>
          </div>
          <div class="ctrl-group" role="group" aria-label="Mode">
            <button class="ctrl-btn" data-set-mode="dark">Dark</button>
            <button class="ctrl-btn" data-set-mode="amoled">AMOLED</button>
            <button class="ctrl-btn" data-set-mode="light">Light</button>
          </div>
          <button class="picks-btn" id="open-picks-modal">My Picks (<span id="picks-count">0</span>/8)</button>
        </div>
      </div>`;
  }

  function renderModal() {
    let m = document.getElementById('picks-modal');
    if (!m) {
      m = document.createElement('div');
      m.id = 'picks-modal';
      m.className = 'modal-backdrop';
      m.innerHTML = `
        <div class="modal-card">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:12px;margin-bottom:10px;">
            <h2 style="margin:0;font-size:18px;">Your Selected UI Variants</h2>
            <button class="ctrl-btn active" id="close-picks-modal">Close</button>
          </div>
          <p style="margin:0 0 10px;font-size:12.5px;color:var(--desk-muted);">
            Copy this summary and paste it back into chat so Sally & Amelia know exactly which variants to lock into DESIGN.md and implement.
          </p>
          <pre id="picks-output"></pre>
          <div style="display:flex;gap:8px;margin-top:12px;flex-wrap:wrap;">
            <button class="picks-btn" id="copy-picks-btn">Copy Summary</button>
            <button class="ctrl-btn" id="clear-picks-btn" style="border:1px solid var(--desk-border);">Reset All Picks</button>
          </div>
        </div>`;
      document.body.appendChild(m);
    }
    m.addEventListener('click', e => { if (e.target === m) m.classList.remove('open'); });
    document.getElementById('close-picks-modal').addEventListener('click', () => m.classList.remove('open'));
    document.getElementById('copy-picks-btn').addEventListener('click', () => {
      const txt = document.getElementById('picks-output').textContent;
      navigator.clipboard?.writeText(txt).then(() => {
        const b = document.getElementById('copy-picks-btn');
        b.textContent = 'Copied!';
        setTimeout(() => { b.textContent = 'Copy Summary'; }, 1600);
      });
    });
    document.getElementById('clear-picks-btn').addEventListener('click', () => {
      saveJson(STORE_PICKS, {});
      syncPicksUi();
      openPicksModal();
    });
  }

  function buildPicksText() {
    const picks = loadJson(STORE_PICKS, {});
    const lines = ['# health ++ — Selected Epic 2 UI Variants', ''];
    let count = 0;
    PAGES.slice(1).forEach(p => {
      const key = p.file.replace('.html', '');
      const entry = picks[key];
      if (entry && (entry.variant || entry.note)) {
        count++;
        lines.push(`- **${p.label}**: ${entry.variant ? `${entry.variant} (${entry.variantTitle || ''})` : 'No variant picked yet'}${entry.note ? ` — Note: ${entry.note}` : ''}`);
      } else {
        lines.push(`- **${p.label}**: (not picked yet)`);
      }
    });
    lines.push('', `Total picked: ${count}/8`);
    return lines.join('\n');
  }

  function openPicksModal() {
    document.getElementById('picks-output').textContent = buildPicksText();
    document.getElementById('picks-modal').classList.add('open');
  }

  function syncPicksUi() {
    const picks = loadJson(STORE_PICKS, {});
    const pickedPages = Object.values(picks).filter(v => v && v.variant).length;
    const cnt = document.getElementById('picks-count');
    if (cnt) cnt.textContent = String(pickedPages);

    if (pageId) {
      const current = picks[pageId] || {};
      document.querySelectorAll('.variant-col').forEach(col => {
        const vId = col.dataset.variant;
        const isPicked = current.variant === vId;
        col.classList.toggle('picked', isPicked);
        const btn = col.querySelector('.pick-btn');
        if (btn) btn.textContent = isPicked ? '✓ Picked' : 'Pick this';
      });
      const pill = document.getElementById('current-pick-pill');
      if (pill) pill.textContent = current.variant ? `Picked: ${current.variant}` : 'Not picked yet';
      const note = document.getElementById('page-note-input');
      if (note && document.activeElement !== note) note.value = current.note || '';
    }

    // Hub page live status badges
    document.querySelectorAll('[data-hub-pick]').forEach(el => {
      const entry = picks[el.dataset.hubPick];
      el.textContent = entry && entry.variant ? `Picked: ${entry.variant}` : '0 picked — click to compare';
      el.className = entry && entry.variant ? 'badge ok' : 'badge neutral';
    });
  }

  function wireInteractions() {
    const theme = loadJson(STORE_THEME, { palette: 'default', mode: 'dark' });
    applyTheme(theme);

    document.addEventListener('click', e => {
      const pal = e.target.closest('[data-set-palette]');
      if (pal) {
        const t = loadJson(STORE_THEME, { palette: 'default', mode: 'dark' });
        t.palette = pal.dataset.setPalette;
        applyTheme(t);
        return;
      }
      const md = e.target.closest('[data-set-mode]');
      if (md) {
        const t = loadJson(STORE_THEME, { palette: 'default', mode: 'dark' });
        t.mode = md.dataset.setMode;
        applyTheme(t);
        return;
      }
      const pick = e.target.closest('.pick-btn');
      if (pick && pageId) {
        const col = pick.closest('.variant-col');
        const vId = col.dataset.variant;
        const vTitle = col.querySelector('h2')?.textContent?.trim() || '';
        const picks = loadJson(STORE_PICKS, {});
        picks[pageId] = Object.assign({}, picks[pageId], { variant: vId, variantTitle: vTitle, pageTitle });
        saveJson(STORE_PICKS, picks);
        syncPicksUi();
        return;
      }
      const toggle = e.target.closest('.toggle');
      if (toggle) {
        toggle.classList.toggle('on');
        return;
      }
      const tab = e.target.closest('.seg-tab[data-tab-target]');
      if (tab) {
        const scope = tab.closest('.phone') || tab.closest('.variant-col');
        const group = tab.dataset.tabGroup || 'default';
        scope.querySelectorAll(`.seg-tab[data-tab-group="${group}"]`).forEach(t => t.classList.toggle('active', t === tab));
        scope.querySelectorAll(`[data-tab-panel][data-tab-group="${group}"]`).forEach(p => {
          p.style.display = p.dataset.tabPanel === tab.dataset.tabTarget ? '' : 'none';
        });
      }
    });

    const note = document.getElementById('page-note-input');
    if (note && pageId) {
      note.addEventListener('input', () => {
        const picks = loadJson(STORE_PICKS, {});
        picks[pageId] = Object.assign({}, picks[pageId], { note: note.value, pageTitle });
        saveJson(STORE_PICKS, picks);
        syncPicksUi();
      });
    }

    const openBtn = document.getElementById('open-picks-modal');
    if (openBtn) openBtn.addEventListener('click', openPicksModal);
  }

  document.addEventListener('DOMContentLoaded', () => {
    renderStudioBar();
    renderModal();
    wireInteractions();
    syncPicksUi();
  });
})();
