/**
 * CyberGuard ScamShield — Frosted Aurora Call Simulator
 * Wired to GET /api/scenarios and POST /api/scenarios/{id}/evaluate (persists to Firestore).
 */
const CallSimulator = (() => {
  let scenarios = [];
  let activeScenario = null;
  let currentStepIndex = 0;
  let resilienceScore = 50;
  let timerInterval = null;
  let elapsedSeconds = 0;
  let stepEvaluated = false;
  let lastEvalResult = null;

  function formatTimer(sec) {
    const m = String(Math.floor(sec / 60)).padStart(2, '0');
    const s = String(sec % 60).padStart(2, '0');
    return `${m}:${s}`;
  }

  function startCallTimer() {
    stopCallTimer();
    elapsedSeconds = 0;
    const el = document.getElementById('sim-call-timer');
    if (el) el.textContent = '00:00';
    timerInterval = setInterval(() => {
      elapsedSeconds += 1;
      const timerEl = document.getElementById('sim-call-timer');
      if (timerEl) timerEl.textContent = formatTimer(elapsedSeconds);
    }, 1000);
  }

  function stopCallTimer() {
    if (timerInterval) {
      clearInterval(timerInterval);
      timerInterval = null;
    }
  }

  async function init(onToast) {
    try {
      scenarios = await ApiClient.getScenarios();
      renderScenarioSelector();
      if (scenarios.length > 0 && !activeScenario) {
        selectScenario(scenarios[0].id);
      }
      return scenarios;
    } catch (err) {
      if (onToast) onToast(`Failed to load scenarios: ${err.message}`, 'error');
      return [];
    }
  }

  function renderScenarioSelector() {
    const container = document.getElementById('sim-scenario-list');
    if (!container) return;

    container.innerHTML = scenarios.map(sc => {
      const isSelected = activeScenario && activeScenario.id === sc.id;
      const diffColor = sc.difficulty === 'HARD'
        ? 'text-rose-700 bg-rose-50 border-rose-200'
        : sc.difficulty === 'MEDIUM'
          ? 'text-amber-700 bg-amber-50 border-amber-200'
          : 'text-emerald-700 bg-emerald-50 border-emerald-200';

      return `
        <button onclick="CallSimulator.selectScenario(${sc.id})"
          class="w-full text-left p-3.5 rounded-xl border transition-all ${
            isSelected
              ? 'bg-white/95 border-indigo-400 shadow-sm'
              : 'bg-white/55 border-white/80 hover:bg-white/85'
          }">
          <div class="flex items-center justify-between gap-2 mb-1">
            <span class="text-[11px] font-mono-hud uppercase tracking-wider text-slate-500">${sc.category}</span>
            <span class="text-[10px] font-semibold px-2 py-0.5 rounded-full border ${diffColor}">${sc.difficulty}</span>
          </div>
          <div class="text-sm font-semibold text-slate-900">${sc.title}</div>
          <div class="text-xs text-slate-600 mt-1 line-clamp-2">${sc.description}</div>
        </button>
      `;
    }).join('');
  }

  function selectScenario(id) {
    const found = scenarios.find(s => s.id === id);
    if (!found) return;
    activeScenario = found;
    currentStepIndex = 0;
    resilienceScore = 50;
    stepEvaluated = false;
    lastEvalResult = null;
    renderScenarioSelector();
    startCallTimer();
    renderActiveCall();
  }

  function renderActiveCall() {
    if (!activeScenario) return;
    const step = activeScenario.steps[currentStepIndex];
    const titleEl = document.getElementById('sim-caller-title');
    const stepBadgeEl = document.getElementById('sim-step-badge');
    const behaviorEl = document.getElementById('sim-caller-behavior');
    const dialogueEl = document.getElementById('sim-dialogue-text');
    const choicesEl = document.getElementById('sim-choices');
    const feedbackEl = document.getElementById('sim-feedback-box');
    const resilienceEl = document.getElementById('sim-resilience-score');

    if (titleEl) titleEl.textContent = activeScenario.title;
    if (stepBadgeEl) stepBadgeEl.textContent = `STEP ${step.stepNumber} / ${activeScenario.steps.length}`;
    if (behaviorEl) behaviorEl.textContent = step.callerBehavior;
    if (dialogueEl) dialogueEl.textContent = `"${step.dialogue}"`;
    if (resilienceEl) resilienceEl.textContent = `${Math.max(0, Math.min(100, resilienceScore))}%`;

    if (choicesEl) {
      choicesEl.innerHTML = step.choices.map(choice => {
        const disabledAttr = stepEvaluated ? 'disabled' : '';
        const selected = lastEvalResult && lastEvalResult.selectedChoiceKey === choice.choiceKey;
        let cls = 'bg-white/70 border-white/90 text-slate-800 hover:border-indigo-300 hover:bg-white';
        if (stepEvaluated && selected) {
          cls = lastEvalResult.safe
            ? 'bg-emerald-50/90 border-emerald-400 text-emerald-950'
            : 'bg-amber-50/90 border-amber-400 text-amber-950';
        } else if (stepEvaluated) {
          cls = 'bg-white/40 border-white/60 text-slate-400 opacity-65';
        }

        return `
          <button ${disabledAttr} onclick="CallSimulator.submitChoice('${choice.choiceKey}')"
            class="w-full text-left p-3.5 rounded-xl border transition-all flex items-start gap-3 ${cls}">
            <span class="w-6 h-6 rounded-md bg-white border border-slate-200 text-slate-700 flex items-center justify-center text-xs font-mono-hud font-bold shrink-0 mt-0.5">
              ${choice.choiceKey}
            </span>
            <span class="text-sm leading-relaxed">${choice.text}</span>
          </button>
        `;
      }).join('');
    }

    if (feedbackEl) {
      if (!stepEvaluated || !lastEvalResult) {
        feedbackEl.classList.add('hidden');
      } else {
        feedbackEl.classList.remove('hidden');
        const safe = lastEvalResult.safe;
        const badgeCls = safe
          ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
          : 'bg-rose-50 text-rose-700 border-rose-200';
        const nextBtn = lastEvalResult.completed
          ? `<button onclick="CallSimulator.selectScenario(${activeScenario.id})" class="px-4 py-2 rounded-lg bg-white hover:bg-slate-50 text-xs font-semibold text-slate-800 border border-slate-200">Restart Scenario</button>`
          : `<button onclick="CallSimulator.nextStep()" class="btn-aurora px-4 py-2 rounded-lg text-xs font-semibold">Next Step →</button>`;

        feedbackEl.innerHTML = `
          <div class="p-4 rounded-xl border ${safe ? 'border-emerald-200 bg-emerald-50/80' : 'border-amber-200 bg-amber-50/80'} space-y-3">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <span class="text-xs font-semibold px-2.5 py-1 rounded-full border ${badgeCls}">
                ${safe ? 'SAFE RESPONSE' : 'HIGH-RISK TRAP'} (${lastEvalResult.riskImpact > 0 ? '+' : ''}${lastEvalResult.riskImpact} Risk)
              </span>
              <span class="text-xs font-mono-hud text-slate-700 font-medium">Tactic: ${lastEvalResult.psychologicalTactic}</span>
            </div>
            <p class="text-sm text-slate-900 font-medium">${lastEvalResult.choiceFeedback}</p>
            <p class="text-xs text-slate-700 leading-relaxed border-t border-slate-200/80 pt-2.5">${lastEvalResult.educationalFeedback}</p>
            <div class="flex justify-end pt-1">${nextBtn}</div>
          </div>
        `;
      }
    }
  }

  async function submitChoice(choiceKey) {
    if (!activeScenario || stepEvaluated) return;
    const step = activeScenario.steps[currentStepIndex];
    try {
      const result = await ApiClient.evaluateScenarioStep(activeScenario.id, step.stepNumber, choiceKey);
      stepEvaluated = true;
      lastEvalResult = result;
      resilienceScore = Math.max(0, Math.min(100, resilienceScore - result.riskImpact));
      if (result.completed) {
        stopCallTimer();
        if (window.SocApp && window.SocApp.refreshTelemetry) {
          window.SocApp.refreshTelemetry();
        }
      }
      renderActiveCall();
    } catch (err) {
      if (window.SocApp && window.SocApp.showToast) {
        window.SocApp.showToast(`Evaluation failed: ${err.message}`, 'error');
      }
    }
  }

  function nextStep() {
    if (!activeScenario) return;
    if (currentStepIndex < activeScenario.steps.length - 1) {
      currentStepIndex += 1;
      stepEvaluated = false;
      lastEvalResult = null;
      renderActiveCall();
    }
  }

  return {
    init,
    selectScenario,
    submitChoice,
    nextStep
  };
})();
