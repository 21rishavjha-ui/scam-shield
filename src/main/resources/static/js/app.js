/**
 * CyberGuard ScamShield — Frosted Aurora Dynamic SOC Controller
 * 60fps cursor-reactive micro-interactions, 15s Firestore telemetry sync,
 * Smart OmniScan (⌘K), interactive India Threat Map, and 6-view routing.
 */
const SocApp = (() => {
  let vcSelectedFile = null;
  let apkManifestFile = null;
  let apkActiveTab = 'text';
  let currentIntelCategory = '';
  let currentIntelCity = '';
  let telemetryTimer = null;
  let cachedScenarios = [];

  const kpiValues = {
    reports: 0,
    critical: 0,
    upvotes: 0,
    sessions: 0
  };

  const VIEW_TITLES = {
    overview: { title: 'Command Overview', sub: 'Real-time Firestore threat telemetry & multi-vector diagnostics' },
    videocall: { title: 'Video Call & Digital Arrest Lab', sub: 'BufferedImage RGB variance, edge contrast & coercion forensics' },
    phishing: { title: 'Phishing URL & SMS Lab', sub: 'URI structure, punycode, TLD & brand typosquatting analysis' },
    apk: { title: 'Android APK Manifest X-Ray', sub: 'XXE-safe XML parsing & trojan permission combination matrix' },
    simulator: { title: 'Digital Arrest Simulator', sub: 'Interactive incoming call defense & psychological tactic training' },
    intel: { title: 'Community Threat Intel Board', sub: 'Live Firestore scam indicator feed, city filter & upvoting' }
  };

  // ==================== 60FPS CURSOR ENGINE ====================
  function initCursorEffects() {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      return;
    }

    let targetX = window.innerWidth * 0.5;
    let targetY = window.innerHeight * 0.3;
    let currentX = targetX;
    let currentY = targetY;
    let rafRunning = false;

    function tick() {
      currentX += (targetX - currentX) * 0.14;
      currentY += (targetY - currentY) * 0.14;
      document.documentElement.style.setProperty('--cursor-x', `${currentX.toFixed(1)}px`);
      document.documentElement.style.setProperty('--cursor-y', `${currentY.toFixed(1)}px`);

      if (Math.abs(targetX - currentX) > 0.3 || Math.abs(targetY - currentY) > 0.3) {
        requestAnimationFrame(tick);
      } else {
        rafRunning = false;
      }
    }

    window.addEventListener('pointermove', e => {
      targetX = e.clientX;
      targetY = e.clientY;
      if (!rafRunning) {
        rafRunning = true;
        requestAnimationFrame(tick);
      }
    }, { passive: true });

    // Card border spotlight + damped 3D tilt (max 3.5deg)
    document.querySelectorAll('.aurora-card[data-tilt="true"]').forEach(card => {
      card.addEventListener('pointermove', e => {
        const rect = card.getBoundingClientRect();
        const x = e.clientX - rect.left;
        const y = e.clientY - rect.top;
        card.style.setProperty('--card-mx', `${x.toFixed(1)}px`);
        card.style.setProperty('--card-my', `${y.toFixed(1)}px`);

        const normX = (x / rect.width) - 0.5;
        const normY = (y / rect.height) - 0.5;
        const rotateY = (normX * 7).toFixed(2);   // max +/- 3.5deg
        const rotateX = (-normY * 7).toFixed(2);  // max +/- 3.5deg
        card.style.transform = `perspective(900px) rotateX(${rotateX}deg) rotateY(${rotateY}deg) translateY(-2px)`;
      });

      card.addEventListener('pointerleave', () => {
        card.style.transform = '';
      });
    });

    // Magnetic buttons
    document.querySelectorAll('.magnetic-btn').forEach(btn => {
      btn.addEventListener('pointermove', e => {
        const rect = btn.getBoundingClientRect();
        const dx = ((e.clientX - rect.left) / rect.width - 0.5) * 8;
        const dy = ((e.clientY - rect.top) / rect.height - 0.5) * 6;
        btn.style.transform = `translate3d(${dx.toFixed(1)}px, ${dy.toFixed(1)}px, 0)`;
      });
      btn.addEventListener('pointerleave', () => {
        btn.style.transform = '';
      });
    });
  }

  // ==================== TOAST & UTILITIES ====================
  function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    if (!container) return;

    const styles = {
      success: 'border-emerald-200 bg-white/90 text-emerald-900',
      error: 'border-rose-200 bg-white/90 text-rose-900',
      info: 'border-indigo-200 bg-white/90 text-slate-900'
    };

    const dotColor = type === 'error' ? 'bg-rose-500' : type === 'success' ? 'bg-teal-500' : 'bg-indigo-500';
    const toast = document.createElement('div');
    toast.className = `px-4 py-3 rounded-xl border text-xs font-medium shadow-lg backdrop-blur-md flex items-center gap-2.5 transition-all ${styles[type] || styles.info}`;
    toast.innerHTML = `<span class="w-2 h-2 rounded-full ${dotColor}"></span><span>${escapeHtml(message)}</span>`;
    container.appendChild(toast);

    setTimeout(() => {
      toast.style.opacity = '0';
      toast.style.transform = 'translateY(6px)';
      setTimeout(() => toast.remove(), 250);
    }, 3400);
  }

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function animateCount(elementId, fromVal, toVal, duration = 550) {
    const el = document.getElementById(elementId);
    if (!el) return;
    if (fromVal === toVal) {
      el.textContent = toVal;
      return;
    }
    const start = performance.now();
    function frame(now) {
      const t = Math.min(1, (now - start) / duration);
      const eased = 1 - Math.pow(1 - t, 3);
      el.textContent = Math.round(fromVal + (toVal - fromVal) * eased);
      if (t < 1) {
        requestAnimationFrame(frame);
      } else {
        el.textContent = toVal;
      }
    }
    requestAnimationFrame(frame);
  }

  function switchView(viewId) {
    document.querySelectorAll('.view-section').forEach(el => el.classList.add('hidden'));
    const target = document.getElementById(`view-${viewId}`);
    if (target) target.classList.remove('hidden');

    document.querySelectorAll('.nav-item').forEach(btn => {
      btn.classList.toggle('active', btn.dataset.view === viewId);
    });

    const meta = VIEW_TITLES[viewId] || VIEW_TITLES.overview;
    setText('topbar-title', meta.title);
    setText('topbar-subtitle', meta.sub);

    if (viewId === 'overview') refreshTelemetry();
    if (viewId === 'intel') loadIntelBoard(currentIntelCategory, currentIntelCity);
    if (viewId === 'simulator' && cachedScenarios.length === 0) {
      CallSimulator.init(showToast).then(s => { cachedScenarios = s; });
    }
  }

  function categoryBadgeClasses(category) {
    switch ((category || '').toUpperCase()) {
      case 'DIGITAL_ARREST':
        return 'bg-rose-50 text-rose-700 border-rose-200';
      case 'PHISHING_SMS':
      case 'PHISHING_URL':
        return 'bg-amber-50 text-amber-700 border-amber-200';
      case 'UPI_SCAM':
      case 'QR_REFUND_SCAM':
        return 'bg-indigo-50 text-indigo-700 border-indigo-200';
      case 'COURIER_PARCEL':
        return 'bg-sky-50 text-sky-700 border-sky-200';
      case 'MALICIOUS_APK':
        return 'bg-violet-50 text-violet-700 border-violet-200';
      default:
        return 'bg-slate-100 text-slate-700 border-slate-200';
    }
  }

  function verdictBadgeHtml(verdict, score) {
    const cls = score >= 65
      ? 'bg-rose-50 text-rose-700 border-rose-200'
      : score >= 30
        ? 'bg-amber-50 text-amber-700 border-amber-200'
        : 'bg-teal-50 text-teal-700 border-teal-200';
    return `<span class="text-xs font-mono-hud font-semibold px-3 py-1 rounded-full border ${cls}">${escapeHtml(verdict)}</span>`;
  }

  function renderSegmentedLed(containerId, score, segments = 18) {
    const el = document.getElementById(containerId);
    if (!el) return;
    const filled = Math.round((Math.max(0, Math.min(100, score)) / 100) * segments);
    const activeCls = score >= 65 ? 'active-rose' : score >= 30 ? 'active-amber' : 'active-emerald';
    let html = '';
    for (let i = 0; i < segments; i++) {
      html += `<div class="led-segment ${i < filled ? activeCls : ''}"></div>`;
    }
    el.innerHTML = html;
  }

  // ==================== LIVE FIRESTORE TELEMETRY ====================
  async function refreshTelemetry() {
    try {
      const data = await ApiClient.getDashboardTelemetry();

      // Count-up KPIs
      animateCount('kpi-total-reports', kpiValues.reports, data.totalReports || 0);
      animateCount('kpi-critical-reports', kpiValues.critical, data.criticalAlertsCount || 0);
      animateCount('kpi-total-upvotes', kpiValues.upvotes, data.totalUpvotes || 0);
      animateCount('kpi-sessions-count', kpiValues.sessions, data.simulatedSessionsCount || 0);

      kpiValues.reports = data.totalReports || 0;
      kpiValues.critical = data.criticalAlertsCount || 0;
      kpiValues.upvotes = data.totalUpvotes || 0;
      kpiValues.sessions = data.simulatedSessionsCount || 0;

      // Notification bell count
      setText('notif-badge-count', data.criticalAlertsCount || 0);

      // SVG Sparklines
      const sp = data.sparklines || {};
      setHtml('spark-reports', SocCharts.buildSparklineSvg(sp.reports, '#6366f1'));
      setHtml('spark-critical', SocCharts.buildSparklineSvg(sp.critical, '#f43f5e'));
      setHtml('spark-upvotes', SocCharts.buildSparklineSvg(sp.upvotes, '#14b8a6'));
      setHtml('spark-sessions', SocCharts.buildSparklineSvg(sp.sessions, '#f59e0b'));

      // Command Overview Multi-Axis Threat Matrix (latestScanSummary)
      const latest = data.latestScanSummary || {};
      const scanScore = Number(latest.riskScore || 0);
      const scanVerdict = latest.verdict || 'NO_SCANS_YET';
      setText('overview-risk-score', `${scanScore}%`);
      setHtml('overview-verdict-badge', verdictBadgeHtml(scanVerdict, scanScore));
      SocCharts.renderRiskGauge('overview-risk-gauge', scanScore);
      SocCharts.renderThreatRadar('overview-radar-chart', latest.radarMetrics || {});

      // Interactive India Map hotspots
      renderIndiaMapHotspots(data.cityHotspots || {});

      // Dynamic Live Marquee Ticker
      renderLiveTicker(data.latestAlerts || []);
    } catch (err) {
      showToast(`Telemetry sync error: ${err.message}`, 'error');
    }
  }

  function renderIndiaMapHotspots(cityHotspots) {
    const cities = ['Delhi', 'Mumbai', 'Bengaluru', 'Hyderabad', 'Kolkata'];
    cities.forEach(city => {
      const count = cityHotspots[city] ?? 0;
      const badgeEl = document.getElementById(`map-count-${city.toLowerCase()}`);
      if (badgeEl) badgeEl.textContent = count;
    });

    const summaryEl = document.getElementById('india-city-pills');
    if (summaryEl) {
      summaryEl.innerHTML = cities.map(city => {
        const count = cityHotspots[city] ?? 0;
        return `
          <button onclick="SocApp.openIntelByCity('${city}')"
            class="px-2.5 py-1 rounded-lg bg-white/75 hover:bg-white border border-white/90 text-[11px] font-mono-hud text-slate-700 flex items-center gap-1.5 transition-all shadow-xs">
            <span class="w-1.5 h-1.5 rounded-full bg-indigo-500"></span>
            <span>${city}:</span>
            <strong class="text-slate-900">${count}</strong>
          </button>
        `;
      }).join('');
    }
  }

  function setupIndiaMapTooltips() {
    const tooltip = document.getElementById('india-map-tooltip');
    document.querySelectorAll('.india-city-pin').forEach(pin => {
      pin.addEventListener('mouseenter', () => {
        if (!tooltip) return;
        const city = pin.dataset.city;
        const count = document.getElementById(`map-count-${city.toLowerCase()}`)?.textContent || '0';
        tooltip.textContent = `${city}: ${count} active threat report(s) — click to filter`;
        tooltip.classList.remove('hidden');
      });
      pin.addEventListener('mouseleave', () => {
        if (tooltip) tooltip.classList.add('hidden');
      });
      pin.addEventListener('click', () => {
        openIntelByCity(pin.dataset.city);
      });
    });
  }

  function renderLiveTicker(alerts) {
    const track = document.getElementById('live-ticker-track');
    if (!track) return;
    if (!alerts || alerts.length === 0) {
      track.innerHTML = `<span class="text-xs text-slate-500 px-4">Listening to Cloud Firestore live threat stream...</span>`;
      return;
    }

    const itemsHtml = alerts.map(a => `
      <button onclick="SocApp.openIntelFromTicker('${escapeHtml(a.category || '')}')"
        class="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-white/75 hover:bg-white border border-white/90 text-xs transition-all shrink-0 cursor-pointer">
        <span class="w-1.5 h-1.5 rounded-full ${a.severity === 'HIGH' || a.severity === 'CRITICAL' ? 'bg-rose-500' : 'bg-amber-500'}"></span>
        <span class="font-mono-hud font-semibold text-indigo-700">${escapeHtml(a.category)}</span>
        <span class="font-mono-hud text-slate-800">${escapeHtml(a.indicator)}</span>
        <span class="text-slate-500">(${escapeHtml(a.city || 'India')})</span>
      </button>
    `).join('');

    // Duplicate once for seamless continuous CSS marquee loop
    track.innerHTML = itemsHtml + itemsHtml;
  }

  function openIntelFromTicker(category) {
    currentIntelCity = '';
    currentIntelCategory = category || '';
    switchView('intel');
  }

  function openIntelByCity(city) {
    currentIntelCategory = '';
    currentIntelCity = city || '';
    switchView('intel');
  }

  // ==================== SMART OMNISCAN (⌘K) ====================
  function setupOmniScan() {
    const input = document.getElementById('omniscan-input');
    if (!input) return;

    window.addEventListener('keydown', e => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        input.focus();
        input.select();
      }
    });

    input.addEventListener('keydown', e => {
      if (e.key === 'Enter') {
        e.preventDefault();
        runOmniScan();
      }
    });
  }

  async function runOmniScan() {
    const inputEl = document.getElementById('omniscan-input');
    const raw = (inputEl?.value || '').trim();
    if (!raw) {
      switchView('videocall');
      showToast('Enter a URL, SMS, or Android permission in OmniScan (⌘K)', 'info');
      return;
    }

    const upper = raw.toUpperCase();
    const looksLikePermissions =
      upper.includes('ANDROID.PERMISSION.') ||
      ['READ_SMS', 'RECEIVE_SMS', 'BIND_ACCESSIBILITY_SERVICE', 'SYSTEM_ALERT_WINDOW', 'REQUEST_INSTALL_PACKAGES']
        .some(p => upper.includes(p));

    if (looksLikePermissions) {
      switchView('apk');
      switchApkTab('text');
      const permEl = document.getElementById('apk-permissions-text');
      if (permEl) permEl.value = raw;
      await runApkScan();
    } else {
      switchView('phishing');
      const phishEl = document.getElementById('phish-input');
      const phishType = document.getElementById('phish-type');
      if (phishEl) phishEl.value = raw;
      if (phishType) {
        phishType.value = (!raw.includes(' ') && (raw.startsWith('http') || raw.includes('.'))) ? 'URL' : 'URL_OR_SMS';
      }
      await runPhishingScan();
    }
  }

  // ==================== VIDEO CALL LAB ====================
  function setupVideoCallLab() {
    const dropzone = document.getElementById('vc-dropzone');
    const fileInput = document.getElementById('vc-file-input');

    if (dropzone && fileInput) {
      dropzone.addEventListener('click', () => fileInput.click());
      fileInput.addEventListener('change', e => {
        if (e.target.files && e.target.files[0]) handleVideoImage(e.target.files[0]);
      });
      dropzone.addEventListener('dragover', e => {
        e.preventDefault();
        dropzone.classList.add('border-indigo-400', 'bg-white/90');
      });
      dropzone.addEventListener('dragleave', () => {
        dropzone.classList.remove('border-indigo-400', 'bg-white/90');
      });
      dropzone.addEventListener('drop', e => {
        e.preventDefault();
        dropzone.classList.remove('border-indigo-400', 'bg-white/90');
        if (e.dataTransfer.files && e.dataTransfer.files[0]) {
          handleVideoImage(e.dataTransfer.files[0]);
        }
      });
    }

    document.querySelectorAll('.vc-flag-chip').forEach(chip => {
      chip.addEventListener('click', () => chip.classList.toggle('selected'));
    });
  }

  function handleVideoImage(file) {
    vcSelectedFile = file;
    const reader = new FileReader();
    reader.onload = ev => {
      const img = document.getElementById('vc-preview-img');
      const placeholder = document.getElementById('vc-preview-placeholder');
      if (img && placeholder) {
        img.src = ev.target.result;
        img.classList.remove('hidden');
        placeholder.classList.add('hidden');
      }
    };
    reader.readAsDataURL(file);
  }

  function loadFakeCbiPreset() {
    const canvas = document.createElement('canvas');
    canvas.width = 480;
    canvas.height = 270;
    const ctx = canvas.getContext('2d');
    ctx.fillStyle = '#182235';
    ctx.fillRect(0, 0, 480, 270);
    ctx.fillStyle = '#1f2b42';
    ctx.fillRect(20, 20, 440, 230);
    ctx.fillStyle = '#c49a76';
    ctx.beginPath();
    ctx.arc(240, 115, 42, 0, Math.PI * 2);
    ctx.fill();
    ctx.fillStyle = '#4b3f2f';
    ctx.fillRect(185, 165, 110, 90);
    ctx.fillStyle = '#14b8a6';
    ctx.font = 'bold 14px monospace';
    ctx.fillText('CBI CYBER CELL - MUMBAI', 145, 45);

    canvas.toBlob(blob => {
      if (blob) {
        handleVideoImage(new File([blob], 'fake-cbi-frame.png', { type: 'image/png' }));
      }
    }, 'image/png');

    const presetFlags = new Set([
      'CLAIMED_POLICE_CBI',
      'DEMANDED_CAMERA_ON',
      'THREATENED_ARREST',
      'ASKED_FOR_RBI_SAFE_ACCOUNT',
      'LIP_SYNC_LAG'
    ]);
    document.querySelectorAll('.vc-flag-chip').forEach(chip => {
      chip.classList.toggle('selected', presetFlags.has(chip.dataset.flag));
    });

    const dialogueEl = document.getElementById('vc-dialogue');
    if (dialogueEl) {
      dialogueEl.value = 'This is Inspector Verma from CBI Cyber Crime Cell. Your Aadhaar is linked to a money laundering warrant. You are under Digital Arrest—do not disconnect and transfer ₹2,50,000 to the RBI safe escrow account immediately.';
    }
    showToast('Loaded Sample Fake CBI Video Call preset', 'info');
  }

  async function runVideoCallScan() {
    const laser = document.getElementById('vc-laser-line');
    if (laser) laser.classList.remove('hidden');

    const formData = new FormData();
    if (vcSelectedFile) formData.append('image', vcSelectedFile);
    document.querySelectorAll('.vc-flag-chip.selected').forEach(chip => {
      formData.append('behavioralFlags', chip.dataset.flag);
    });
    const dialogue = (document.getElementById('vc-dialogue')?.value || '').trim();
    if (dialogue) formData.append('callerDialogue', dialogue);

    try {
      const result = await ApiClient.analyzeVideoCall(formData);
      renderVideoCallResult(result);
      showToast('Video Call forensic scan logged to Firestore', 'success');
      refreshTelemetry();
    } catch (err) {
      showToast(`Video Call scan failed: ${err.message}`, 'error');
    } finally {
      setTimeout(() => { if (laser) laser.classList.add('hidden'); }, 650);
    }
  }

  function renderVideoCallResult(res) {
    SocCharts.renderRiskGauge('vc-risk-gauge', res.riskScore);
    SocCharts.renderThreatRadar('vc-radar-chart', res.radarMetrics);
    setText('vc-risk-score', res.riskScore);
    setHtml('vc-verdict-badge', verdictBadgeHtml(res.verdict, res.riskScore));
    renderSegmentedLed('vc-led-bar', res.riskScore, 20);

    const forensicsEl = document.getElementById('vc-forensics-grid');
    if (forensicsEl) {
      const td = res.technicalDetails || {};
      const qVar = td.quadrantRgbVariance || {};
      forensicsEl.innerHTML = `
        <div class="hud-panel p-3">
          <div class="text-[10px] text-slate-500 uppercase tracking-wider font-semibold">Resolution / Aspect</div>
          <div class="text-sm font-mono-hud font-semibold text-slate-900 mt-1">${td.imageAnalyzed ? `${td.resolution} (${td.aspectRatio})` : 'No Frame'}</div>
        </div>
        <div class="hud-panel p-3">
          <div class="text-[10px] text-slate-500 uppercase tracking-wider font-semibold">Center Edge Variance</div>
          <div class="text-sm font-mono-hud font-semibold text-indigo-700 mt-1">${td.centerEdgeContrastVariance ?? '—'}</div>
        </div>
        <div class="hud-panel p-3 col-span-2">
          <div class="text-[10px] text-slate-500 uppercase tracking-wider font-semibold mb-1">Quadrant RGB Variances (TL / TR / BL / BR)</div>
          <div class="grid grid-cols-4 gap-2 text-xs font-mono-hud font-medium text-slate-800">
            <span>${qVar.topLeft ?? '—'}</span>
            <span>${qVar.topRight ?? '—'}</span>
            <span>${qVar.bottomLeft ?? '—'}</span>
            <span>${qVar.bottomRight ?? '—'}</span>
          </div>
        </div>
      `;
    }
    renderRedFlagsList('vc-red-flags', res.redFlags);
  }

  // ==================== PHISHING LAB ====================
  function loadPhishingPreset(key) {
    const inputEl = document.getElementById('phish-input');
    const typeEl = document.getElementById('phish-type');
    if (!inputEl || !typeEl) return;

    if (key === 'safe') {
      inputEl.value = 'https://www.sbi.co.in';
      typeEl.value = 'URL';
    } else if (key === 'sbi') {
      inputEl.value = 'URGENT: Your SBI YONO account is suspended! Complete KYC in 24 hours at https://sbi-kyc-update.xyz/login to avoid permanent block.';
      typeEl.value = 'URL_OR_SMS';
    } else if (key === 'customs') {
      inputEl.value = 'IndiaPost Alert: Your parcel is held at Customs. Pay ₹25 duty via https://indiapost-track.top/fee immediately or parcel will be returned.';
      typeEl.value = 'URL_OR_SMS';
    }
    showToast(`Loaded "${key.toUpperCase()}" phishing preset`, 'info');
  }

  async function runPhishingScan() {
    const input = (document.getElementById('phish-input')?.value || '').trim();
    const type = document.getElementById('phish-type')?.value || 'URL_OR_SMS';
    try {
      const res = await ApiClient.analyzePhishing(input, type);
      SocCharts.renderRiskGauge('phish-risk-gauge', res.riskScore);
      SocCharts.renderThreatRadar('phish-radar-chart', res.radarMetrics);
      setText('phish-risk-score', res.riskScore);
      setHtml('phish-verdict-badge', verdictBadgeHtml(res.verdict, res.riskScore));
      renderSegmentedLed('phish-led-bar', res.riskScore, 20);

      const td = res.technicalDetails || {};
      const urls = td.extractedUrls || [];
      setHtml('phish-tech-badges', `
        <span class="px-2.5 py-1 rounded-lg bg-white/80 border border-white text-xs font-mono-hud text-slate-700">Type: ${escapeHtml(td.inputType || type)}</span>
        <span class="px-2.5 py-1 rounded-lg bg-white/80 border border-white text-xs font-mono-hud text-slate-700">Host: ${escapeHtml(td.analyzedHost || 'None')}</span>
        <span class="px-2.5 py-1 rounded-lg bg-white/80 border border-white text-xs font-mono-hud text-slate-700">URLs Found: ${urls.length}</span>
      `);
      renderRedFlagsList('phish-red-flags', res.redFlags);
      showToast('Phishing analysis logged to Firestore', 'success');
      refreshTelemetry();
    } catch (err) {
      showToast(`Phishing scan error: ${err.message}`, 'error');
    }
  }

  // ==================== APK MANIFEST X-RAY ====================
  function setupApkLab() {
    const fileInput = document.getElementById('apk-manifest-input');
    const dropzone = document.getElementById('apk-dropzone');
    if (dropzone && fileInput) {
      dropzone.addEventListener('click', () => fileInput.click());
      fileInput.addEventListener('change', e => {
        if (e.target.files && e.target.files[0]) {
          apkManifestFile = e.target.files[0];
          setText('apk-manifest-filename', apkManifestFile.name);
        }
      });
    }
  }

  function switchApkTab(tab) {
    apkActiveTab = tab;
    const isText = tab === 'text';
    document.getElementById('apk-panel-text')?.classList.toggle('hidden', !isText);
    document.getElementById('apk-panel-manifest')?.classList.toggle('hidden', isText);

    const textBtn = document.getElementById('apk-tab-text');
    const manBtn = document.getElementById('apk-tab-manifest');
    if (textBtn && manBtn) {
      textBtn.className = isText
        ? 'btn-aurora px-4 py-2 rounded-lg text-xs font-semibold'
        : 'px-4 py-2 rounded-lg text-xs font-semibold bg-white/70 text-slate-600 border border-white/90';
      manBtn.className = !isText
        ? 'btn-aurora px-4 py-2 rounded-lg text-xs font-semibold'
        : 'px-4 py-2 rounded-lg text-xs font-semibold bg-white/70 text-slate-600 border border-white/90';
    }
  }

  function loadTrojanSample() {
    switchApkTab('text');
    const el = document.getElementById('apk-permissions-text');
    if (el) {
      el.value = [
        'android.permission.READ_SMS',
        'android.permission.RECEIVE_SMS',
        'android.permission.BIND_ACCESSIBILITY_SERVICE',
        'android.permission.SYSTEM_ALERT_WINDOW',
        'android.permission.REQUEST_INSTALL_PACKAGES',
        'android.permission.READ_CONTACTS'
      ].join('\n');
    }
    showToast('Loaded Banking Trojan permission sample', 'info');
  }

  async function runApkScan() {
    try {
      let res;
      if (apkActiveTab === 'text') {
        const perms = (document.getElementById('apk-permissions-text')?.value || '').trim();
        res = await ApiClient.analyzeAppText(perms);
      } else {
        if (!apkManifestFile) {
          showToast('Please select an AndroidManifest.xml file first', 'error');
          return;
        }
        const fd = new FormData();
        fd.append('file', apkManifestFile);
        res = await ApiClient.analyzeAppManifest(fd);
      }

      SocCharts.renderRiskGauge('apk-risk-gauge', res.riskScore);
      SocCharts.renderThreatRadar('apk-radar-chart', res.radarMetrics);
      setText('apk-risk-score', res.riskScore);
      setHtml('apk-verdict-badge', verdictBadgeHtml(res.verdict, res.riskScore));
      renderSegmentedLed('apk-led-bar', res.riskScore, 20);

      renderPermissionMatrix(res.permissionBreakdown || []);
      renderPermissionBreakdown(res.permissionBreakdown || []);
      renderRedFlagsList('apk-red-flags', res.redFlags);
      showToast('APK X-Ray logged to Firestore', 'success');
      refreshTelemetry();
    } catch (err) {
      showToast(`APK X-Ray failed: ${err.message}`, 'error');
    }
  }

  function renderPermissionMatrix(breakdown) {
    const el = document.getElementById('apk-matrix');
    if (!el) return;
    const names = new Set(breakdown.map(b => b.name));
    const combos = [
      {
        title: 'OTP Hijacker Trojan',
        perms: ['BIND_ACCESSIBILITY_SERVICE', 'READ_SMS'],
        active: names.has('BIND_ACCESSIBILITY_SERVICE') && (names.has('READ_SMS') || names.has('RECEIVE_SMS'))
      },
      {
        title: 'Overlay Credential Stealer',
        perms: ['BIND_ACCESSIBILITY_SERVICE', 'SYSTEM_ALERT_WINDOW'],
        active: names.has('BIND_ACCESSIBILITY_SERVICE') && names.has('SYSTEM_ALERT_WINDOW')
      },
      {
        title: 'SMS Dropper / Worm',
        perms: ['REQUEST_INSTALL_PACKAGES', 'RECEIVE_SMS'],
        active: names.has('REQUEST_INSTALL_PACKAGES') && (names.has('READ_SMS') || names.has('RECEIVE_SMS'))
      },
      {
        title: 'Covert Spyware Suite',
        perms: ['CAMERA', 'RECORD_AUDIO', 'READ_CONTACTS'],
        active: names.has('CAMERA') && names.has('RECORD_AUDIO') && names.has('READ_CONTACTS')
      }
    ];

    el.innerHTML = combos.map(c => `
      <div class="hud-panel p-3">
        <div class="flex items-center justify-between gap-2">
          <span class="text-xs font-semibold text-slate-900 flex items-center gap-2">
            <span class="w-2 h-2 rounded-full ${c.active ? 'bg-rose-500' : 'bg-teal-500'}"></span>
            ${c.title}
          </span>
          <span class="text-[10px] font-mono-hud font-semibold px-2 py-0.5 rounded-full border ${
            c.active ? 'bg-rose-50 text-rose-700 border-rose-200' : 'bg-teal-50 text-teal-700 border-teal-200'
          }">
            ${c.active ? 'DETECTED' : 'CLEAR'}
          </span>
        </div>
        <div class="text-[11px] font-mono-hud text-slate-500 mt-1.5">${c.perms.join(' + ')}</div>
      </div>
    `).join('');
  }

  function renderPermissionBreakdown(breakdown) {
    const el = document.getElementById('apk-breakdown');
    if (!el) return;
    el.innerHTML = breakdown.map(item => {
      const badge = item.riskLevel === 'CRITICAL'
        ? 'bg-rose-50 text-rose-700 border-rose-200'
        : item.riskLevel === 'HIGH' || item.riskLevel === 'MEDIUM'
          ? 'bg-amber-50 text-amber-700 border-amber-200'
          : 'bg-teal-50 text-teal-700 border-teal-200';
      return `
        <div class="hud-panel p-3">
          <div class="flex items-center justify-between gap-2">
            <span class="text-xs font-mono-hud font-semibold text-slate-900">${escapeHtml(item.name)}</span>
            <span class="text-[10px] font-mono-hud font-semibold px-2 py-0.5 rounded-full border ${badge}">${escapeHtml(item.riskLevel)}</span>
          </div>
          <p class="text-xs text-slate-600 mt-1">${escapeHtml(item.plainEnglishExplanation)}</p>
        </div>
      `;
    }).join('');
  }

  // ==================== THREAT INTEL BOARD ====================
  async function loadIntelBoard(category = '', city = currentIntelCity) {
    currentIntelCategory = category;
    currentIntelCity = city || '';

    document.querySelectorAll('.intel-filter-btn').forEach(btn => {
      const active = (btn.dataset.category || '') === category;
      btn.className = active
        ? 'intel-filter-btn btn-aurora px-3 py-1.5 rounded-full text-xs font-semibold'
        : 'intel-filter-btn px-3 py-1.5 rounded-full text-xs font-medium bg-white/75 text-slate-600 border border-white/90 hover:bg-white transition-all';
    });

    const cityBadge = document.getElementById('intel-city-filter-badge');
    if (cityBadge) {
      if (currentIntelCity) {
        cityBadge.classList.remove('hidden');
        setText('intel-city-name', currentIntelCity);
      } else {
        cityBadge.classList.add('hidden');
      }
    }

    try {
      let reports = await ApiClient.getReports(category);
      if (currentIntelCity) {
        reports = reports.filter(r => (r.city || '').toLowerCase() === currentIntelCity.toLowerCase());
      }

      const grid = document.getElementById('intel-feed-grid');
      if (!grid) return;

      if (reports.length === 0) {
        grid.innerHTML = `<div class="col-span-full aurora-card p-8 text-center text-sm text-slate-500">No Firestore scam reports match this filter.</div>`;
        return;
      }

      grid.innerHTML = reports.map(r => {
        const sevCls = r.severity === 'HIGH' || r.severity === 'CRITICAL'
          ? 'bg-rose-50 text-rose-700 border-rose-200'
          : r.severity === 'MEDIUM'
            ? 'bg-amber-50 text-amber-700 border-amber-200'
            : 'bg-teal-50 text-teal-700 border-teal-200';
        return `
          <div class="aurora-card p-4 flex flex-col justify-between gap-3">
            <div>
              <div class="flex items-center justify-between gap-2 mb-2.5">
                <span class="text-[10px] font-mono-hud font-semibold px-2 py-0.5 rounded-md border ${categoryBadgeClasses(r.category)}">${escapeHtml(r.category)}</span>
                <span class="text-[10px] font-mono-hud font-semibold px-2 py-0.5 rounded-full border ${sevCls}">${escapeHtml(r.severity)}</span>
              </div>
              <div class="text-sm font-mono-hud font-semibold text-slate-900 break-all">${escapeHtml(r.indicator)}</div>
              <p class="text-xs text-slate-600 mt-2 leading-relaxed">${escapeHtml(r.description)}</p>
            </div>
            <div class="flex items-center justify-between pt-3 border-t border-slate-200/70">
              <span class="text-[11px] font-mono-hud text-slate-500">${escapeHtml(r.city || 'India')} • ${(r.createdAt || '').replace('T', ' ').slice(0, 16)}</span>
              <button onclick="SocApp.upvoteReport('${escapeHtml(String(r.id))}')"
                class="px-3 py-1.5 rounded-lg bg-white/80 hover:bg-white border border-white text-xs font-mono-hud font-medium text-slate-700 hover:text-indigo-700 transition-all shadow-xs">
                ▲ Upvote (${r.upvotes})
              </button>
            </div>
          </div>
        `;
      }).join('');
    } catch (err) {
      showToast(`Failed to load threat intel: ${err.message}`, 'error');
    }
  }

  function clearCityFilter() {
    currentIntelCity = '';
    loadIntelBoard(currentIntelCategory, '');
  }

  async function upvoteReport(id) {
    try {
      await ApiClient.upvoteReport(id);
      showToast('Upvoted in Firestore', 'success');
      await loadIntelBoard(currentIntelCategory, currentIntelCity);
      refreshTelemetry();
    } catch (err) {
      showToast(`Upvote failed: ${err.message}`, 'error');
    }
  }

  function openReportModal() {
    document.getElementById('report-modal')?.classList.remove('hidden');
  }

  function closeReportModal() {
    document.getElementById('report-modal')?.classList.add('hidden');
  }

  async function submitNewReport(e) {
    e.preventDefault();
    const category = document.getElementById('rep-category').value;
    const indicator = document.getElementById('rep-indicator').value.trim();
    const city = document.getElementById('rep-city').value;
    const severity = document.getElementById('rep-severity').value;
    const description = document.getElementById('rep-description').value.trim();

    try {
      await ApiClient.createReport({ category, indicator, city, severity, description });
      closeReportModal();
      e.target.reset();
      showToast('Scam indicator persisted to Firestore', 'success');
      await loadIntelBoard(currentIntelCategory, currentIntelCity);
      refreshTelemetry();
    } catch (err) {
      showToast(`Submission failed: ${err.message}`, 'error');
    }
  }

  // ==================== HELPERS ====================
  function renderRedFlagsList(containerId, redFlags = []) {
    const el = document.getElementById(containerId);
    if (!el) return;
    el.innerHTML = redFlags.map(flag => `
      <li class="hud-panel flex items-start gap-2.5 text-xs text-slate-700 p-2.5">
        <span class="w-1.5 h-1.5 rounded-full bg-indigo-500 mt-1.5 shrink-0"></span>
        <span class="leading-relaxed">${escapeHtml(flag)}</span>
      </li>
    `).join('');
  }

  function setText(id, val) {
    const el = document.getElementById(id);
    if (el) el.textContent = val;
  }

  function setHtml(id, html) {
    const el = document.getElementById(id);
    if (el) el.innerHTML = html;
  }

  function init() {
    initCursorEffects();
    setupOmniScan();
    setupIndiaMapTooltips();
    setupVideoCallLab();
    setupApkLab();

    const form = document.getElementById('report-form');
    if (form) form.addEventListener('submit', submitNewReport);

    if (typeof lucide !== 'undefined') {
      lucide.createIcons();
    }

    switchView('overview');
    if (telemetryTimer) clearInterval(telemetryTimer);
    telemetryTimer = setInterval(refreshTelemetry, 15000);
  }

  document.addEventListener('DOMContentLoaded', init);

  return {
    switchView,
    refreshTelemetry,
    runOmniScan,
    openIntelFromTicker,
    openIntelByCity,
    clearCityFilter,
    showToast,
    loadFakeCbiPreset,
    runVideoCallScan,
    loadPhishingPreset,
    runPhishingScan,
    switchApkTab,
    loadTrojanSample,
    runApkScan,
    loadIntelBoard,
    upvoteReport,
    openReportModal,
    closeReportModal
  };
})();
