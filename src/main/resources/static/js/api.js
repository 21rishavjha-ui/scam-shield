/**
 * CyberGuard ScamShield — REST API Client
 * Clean fetch wrappers wired to Firestore-backed Spring Boot endpoints.
 */
const ApiClient = (() => {
  async function handleResponse(response) {
    const contentType = response.headers.get('content-type') || '';
    const payload = contentType.includes('application/json')
      ? await response.json()
      : { message: await response.text() };

    if (!response.ok) {
      const msg = payload.message || payload.error || `HTTP ${response.status}`;
      throw new Error(msg);
    }
    return payload;
  }

  return {
    async getDashboardTelemetry() {
      const res = await fetch('/api/dashboard/telemetry');
      return handleResponse(res);
    },

    async analyzeVideoCall(formData) {
      const res = await fetch('/api/analyze/videocall', {
        method: 'POST',
        body: formData
      });
      return handleResponse(res);
    },

    async analyzePhishing(input, type = 'URL_OR_SMS') {
      const res = await fetch('/api/analyze/phishing', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ input, type })
      });
      return handleResponse(res);
    },

    async analyzeAppText(permissions) {
      const res = await fetch('/api/analyze/app/text', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ permissions })
      });
      return handleResponse(res);
    },

    async analyzeAppManifest(formData) {
      const res = await fetch('/api/analyze/app/manifest', {
        method: 'POST',
        body: formData
      });
      return handleResponse(res);
    },

    async getScenarios() {
      const res = await fetch('/api/scenarios');
      return handleResponse(res);
    },

    async evaluateScenarioStep(scenarioId, stepNumber, choiceKey) {
      const res = await fetch(`/api/scenarios/${scenarioId}/evaluate`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ stepNumber, choiceKey })
      });
      return handleResponse(res);
    },

    async getReports(category = '') {
      const qs = category ? `?category=${encodeURIComponent(category)}` : '';
      const res = await fetch(`/api/reports${qs}`);
      return handleResponse(res);
    },

    async createReport(reportData) {
      const res = await fetch('/api/reports', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(reportData)
      });
      return handleResponse(res);
    },

    async upvoteReport(id) {
      const res = await fetch(`/api/reports/${encodeURIComponent(id)}/upvote`, {
        method: 'POST'
      });
      return handleResponse(res);
    }
  };
})();
