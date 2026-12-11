const API_BASE = '/api';

async function request(path, options = {}) {
  const res = await fetch(`${API_BASE}${path}`, options);
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const data = await res.json();
      if (data?.details?.length) {
        message = `${data.message}: ${data.details.join(', ')}`;
      } else if (data?.message) {
        message = data.message;
      }
    } catch {
      // Ignore parse failures
    }
    throw new Error(message);
  }
  if (res.status === 204) return null;
  return res.json();
}

export const trackerApi = {
  // Users / Friends
  listUsers: () => request('/users'),
  createUser: (payload) =>
    request('/users', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    }),

  // Groups
  listGroups: () => request('/groups'),
  createGroup: (payload) =>
    request('/groups', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    }),
  addGroupMember: (groupId, userId) =>
    request(`/groups/${groupId}/members`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId }),
    }),
  getGroupOverview: (groupId) => request(`/groups/${groupId}/overview`),

  // Expenses
  listExpenses: (groupId, category) => {
    const params = new URLSearchParams();
    if (groupId) params.set('groupId', groupId);
    if (category) params.set('category', category);
    const qs = params.toString();
    return request(`/expenses${qs ? `?${qs}` : ''}`);
  },
  createExpense: (payload) =>
    request('/expenses', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    }),
  deleteExpense: (expenseId) =>
    request(`/expenses/${expenseId}`, { method: 'DELETE' }),

  // Settlements
  recordSettlement: (payload) =>
    request('/settlements', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    }),

  // Analytics & Demo
  getDashboardSummary: () => request('/analytics/summary'),
  seedDemo: () => request('/demo/seed', { method: 'POST' }),
  resetDemo: () => request('/demo/reset', { method: 'POST' }),

  // File I/O URLs & Uploads
  getExportUrl: (groupId, kind) => {
    if (kind === 'expenses-csv') return `${API_BASE}/io/groups/${groupId}/expenses.csv`;
    if (kind === 'debts-csv') return `${API_BASE}/io/groups/${groupId}/debts.csv`;
    return `${API_BASE}/io/groups/${groupId}/report.json`;
  },
  importExpensesFile: (groupId, format, file) => {
    const formData = new FormData();
    formData.append('file', file);
    return request(`/io/groups/${groupId}/import/${format}`, {
      method: 'POST',
      body: formData,
    });
  },
};
