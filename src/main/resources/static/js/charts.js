/**
 * CyberGuard ScamShield — Frosted Aurora Chart.js & SVG Sparkline Helpers
 */
const SocCharts = (() => {
  const instances = {};

  function destroyIfExists(canvasId) {
    if (instances[canvasId]) {
      instances[canvasId].destroy();
      delete instances[canvasId];
    }
  }

  function scoreColor(score) {
    if (score >= 65) return '#f43f5e'; // Glowing Coral-Rose
    if (score >= 30) return '#f59e0b'; // Warm Amber
    return '#14b8a6';                  // Aurora Teal
  }

  const FROSTED_TOOLTIP = {
    backgroundColor: 'rgba(255, 255, 255, 0.96)',
    titleColor: '#0f172a',
    bodyColor: '#475569',
    borderColor: '#e2e8f0',
    borderWidth: 1,
    padding: 10,
    cornerRadius: 10
  };

  function renderRiskGauge(canvasId, score) {
    const canvas = document.getElementById(canvasId);
    if (!canvas || typeof Chart === 'undefined') return;
    destroyIfExists(canvasId);

    const clamped = Math.max(0, Math.min(100, Number(score) || 0));
    const color = scoreColor(clamped);

    instances[canvasId] = new Chart(canvas, {
      type: 'doughnut',
      data: {
        labels: ['Risk', 'Remaining'],
        datasets: [{
          data: [clamped, 100 - clamped],
          backgroundColor: [color, 'rgba(15, 23, 42, 0.08)'],
          borderWidth: 0,
          borderRadius: 8
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        rotation: -120,
        circumference: 240,
        cutout: '78%',
        plugins: {
          legend: { display: false },
          tooltip: { enabled: false }
        },
        animation: { duration: 600 }
      }
    });
  }

  function renderThreatRadar(canvasId, radarMetrics = {}) {
    const canvas = document.getElementById(canvasId);
    if (!canvas || typeof Chart === 'undefined') return;
    destroyIfExists(canvasId);

    const values = [
      radarMetrics.visualTampering || 0,
      radarMetrics.authorityImpersonation || 0,
      radarMetrics.urgencyCoercion || 0,
      radarMetrics.financialTrap || 0,
      radarMetrics.technicalAnomaly || 0
    ];

    instances[canvasId] = new Chart(canvas, {
      type: 'radar',
      data: {
        labels: ['Visual', 'Authority', 'Urgency', 'Financial', 'Technical'],
        datasets: [{
          label: 'Threat Vector',
          data: values,
          backgroundColor: 'rgba(99, 102, 241, 0.16)',
          borderColor: '#6366f1',
          borderWidth: 2,
          pointBackgroundColor: '#14b8a6',
          pointBorderColor: '#ffffff',
          pointBorderWidth: 1.5,
          pointRadius: 3.5
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        scales: {
          r: {
            min: 0,
            max: 100,
            ticks: {
              stepSize: 25,
              display: false
            },
            grid: {
              color: 'rgba(148, 163, 184, 0.35)'
            },
            angleLines: {
              color: 'rgba(148, 163, 184, 0.35)'
            },
            pointLabels: {
              color: '#334155',
              font: { size: 10, family: 'Inter, sans-serif', weight: '600' }
            }
          }
        },
        plugins: {
          legend: { display: false },
          tooltip: FROSTED_TOOLTIP
        }
      }
    });
  }

  function buildSparklineSvg(values = [], strokeColor = '#6366f1') {
    const pts = Array.isArray(values) && values.length > 1 ? values : [0, 1, 1, 2, 2, 3, 4];
    const width = 120;
    const height = 34;
    const pad = 3;
    const min = Math.min(...pts);
    const max = Math.max(...pts);
    const span = max - min || 1;

    const coords = pts.map((v, idx) => {
      const x = (idx / (pts.length - 1)) * (width - pad * 2) + pad;
      const y = height - pad - ((v - min) / span) * (height - pad * 2);
      return `${x.toFixed(1)},${y.toFixed(1)}`;
    });

    const linePath = `M ${coords.join(' L ')}`;
    const areaPath = `${linePath} L ${(width - pad).toFixed(1)},${height} L ${pad},${height} Z`;

    return `
      <svg viewBox="0 0 ${width} ${height}" class="w-full h-8 overflow-visible">
        <path d="${areaPath}" fill="${strokeColor}" fill-opacity="0.12"></path>
        <path d="${linePath}" fill="none" stroke="${strokeColor}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"></path>
      </svg>
    `;
  }

  return {
    renderRiskGauge,
    renderThreatRadar,
    buildSparklineSvg
  };
})();
