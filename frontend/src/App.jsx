import React, { useCallback, useEffect, useState } from 'react';
import {
  Sparkles,
  Users,
  Plus,
  Wallet,
  Layers,
  Receipt,
  GitCompare,
  Trash2,
} from 'lucide-react';
import { trackerApi } from './api/trackerApi.js';
import { formatCents } from './utils/formatters.js';
import Toast from './components/Toast.jsx';
import FriendManagerModal from './components/FriendManagerModal.jsx';
import CreateGroupModal from './components/CreateGroupModal.jsx';

export default function App() {
  const [users, setUsers] = useState([]);
  const [groups, setGroups] = useState([]);
  const [summary, setSummary] = useState(null);
  const [activeGroupId, setActiveGroupId] = useState(null);
  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(true);

  const [showFriendsModal, setShowFriendsModal] = useState(false);
  const [showGroupModal, setShowGroupModal] = useState(false);
  const [toast, setToast] = useState(null);

  const notify = useCallback((message, type = 'success') => {
    setToast({ message, type });
    setTimeout(() => setToast(null), 3500);
  }, []);

  const loadWorkspace = useCallback(
    async (preferredGroupId) => {
      try {
        const [usersData, groupsData, summaryData] = await Promise.all([
          trackerApi.listUsers(),
          trackerApi.listGroups(),
          trackerApi.getDashboardSummary(),
        ]);
        setUsers(usersData);
        setGroups(groupsData);
        setSummary(summaryData);

        const nextGroupId =
          preferredGroupId && groupsData.some((g) => g.id === preferredGroupId)
            ? preferredGroupId
            : activeGroupId && groupsData.some((g) => g.id === activeGroupId)
              ? activeGroupId
              : groupsData[0]?.id || null;

        setActiveGroupId(nextGroupId);
        if (nextGroupId) {
          const ov = await trackerApi.getGroupOverview(nextGroupId);
          setOverview(ov);
        } else {
          setOverview(null);
        }
      } catch (err) {
        notify(err.message, 'error');
      } finally {
        setLoading(false);
      }
    },
    [activeGroupId, notify]
  );

  useEffect(() => {
    loadWorkspace();
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  async function selectGroup(groupId) {
    setActiveGroupId(groupId);
    try {
      const ov = await trackerApi.getGroupOverview(groupId);
      setOverview(ov);
    } catch (err) {
      notify(err.message, 'error');
    }
  }

  async function handleSeedDemo() {
    try {
      const demoGroup = await trackerApi.seedDemo();
      notify('Loaded "Goa Weekend Trip" demo dataset!');
      await loadWorkspace(demoGroup.id);
    } catch (err) {
      notify(err.message, 'error');
    }
  }

  async function handleResetAll() {
    try {
      await trackerApi.resetDemo();
      notify('Cleared all data.');
      setActiveGroupId(null);
      await loadWorkspace(null);
    } catch (err) {
      notify(err.message, 'error');
    }
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-icon">S$</div>
          <div>
            <h1>SmartSplit</h1>
            <span>Java OOP &amp; Greedy Debts</span>
          </div>
        </div>

        <div>
          <div className="sidebar-section-title">
            <span>Expense Groups</span>
            <button
              className="btn btn-sm btn-ghost-dark"
              onClick={() => setShowGroupModal(true)}
              title="New Group"
            >
              <Plus size={14} />
            </button>
          </div>

          <div className="group-nav-list">
            {groups.length === 0 ? (
              <div style={{ color: '#94a3b8', fontSize: '0.84rem', padding: '8px 4px' }}>
                No groups yet. Create one or load demo data.
              </div>
            ) : (
              groups.map((g) => (
                <button
                  key={g.id}
                  className={`group-nav-item ${g.id === activeGroupId ? 'active' : ''}`}
                  onClick={() => selectGroup(g.id)}
                >
                  <span>{g.name}</span>
                  <span className="group-nav-meta">{g.memberIds?.length || 0}</span>
                </button>
              ))
            )}
          </div>
        </div>

        <div className="sidebar-actions">
          <button className="btn btn-ghost-dark" onClick={() => setShowFriendsModal(true)}>
            <Users size={16} />
            Friends ({users.length})
          </button>
          <button className="btn btn-primary" onClick={handleSeedDemo}>
            <Sparkles size={16} />
            Load Demo Trip
          </button>
          <button className="btn btn-ghost-dark" onClick={handleResetAll}>
            <Trash2 size={16} />
            Reset Store
          </button>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <div className="topbar-title">
            <h2>{overview ? overview.group.name : 'Smart Expense & Splitwise Tracker'}</h2>
            <p>
              {overview?.group?.description ||
                'Track shared expenses and minimize settlements using HashMap + PriorityQueue.'}
            </p>
          </div>
          <div className="action-row">
            <button className="btn" onClick={() => setShowFriendsModal(true)}>
              <Users size={16} /> Manage Friends
            </button>
            <button className="btn btn-primary" onClick={() => setShowGroupModal(true)}>
              <Plus size={16} /> New Group
            </button>
          </div>
        </header>

        <section className="kpi-grid">
          <div className="card">
            <div className="kpi-label">
              <span>Total Tracked Volume</span>
              <Wallet size={16} color="#10b981" />
            </div>
            <div className="kpi-value">{formatCents(summary?.totalVolumeCents || 0)}</div>
          </div>
          <div className="card">
            <div className="kpi-label">
              <span>Active Groups</span>
              <Layers size={16} color="#6366f1" />
            </div>
            <div className="kpi-value">{summary?.groupCount ?? 0}</div>
          </div>
          <div className="card">
            <div className="kpi-label">
              <span>Logged Expenses</span>
              <Receipt size={16} color="#f59e0b" />
            </div>
            <div className="kpi-value">{summary?.expenseCount ?? 0}</div>
          </div>
          <div className="card">
            <div className="kpi-label">
              <span>Transactions Saved</span>
              <GitCompare size={16} color="#059669" />
            </div>
            <div className="kpi-value">{overview?.transactionsSaved ?? 0}</div>
          </div>
        </section>

        {loading ? (
          <div className="card empty-state">Loading tracker workspace...</div>
        ) : !overview ? (
          <div className="card empty-state">
            <h3>Welcome to SmartSplit</h3>
            <p>
              Click <strong>Load Demo Trip</strong> in the sidebar to inspect the Goa Weekend Trip
              example, or create friends and a group to begin.
            </p>
            <button className="btn btn-primary" onClick={handleSeedDemo}>
              <Sparkles size={16} /> Load Demo Trip
            </button>
          </div>
        ) : (
          <div className="card">
            <div className="card-header">
              <h3>Group Members ({overview.members.length})</h3>
              <span className="badge badge-indigo">
                {overview.expenses.length} expenses • {formatCents(overview.totalSpentCents)} total
              </span>
            </div>
            <div className="balance-list">
              {overview.members.map((m) => {
                const bal = overview.netBalances[m.id] || 0;
                return (
                  <div className="balance-row" key={m.id}>
                    <div className="balance-user">
                      <strong>{m.name}</strong>
                      <span style={{ color: '#64748b', fontSize: '0.82rem' }}>{m.email}</span>
                    </div>
                    <span className={bal > 0 ? 'positive' : bal < 0 ? 'negative' : 'neutral'}>
                      {bal > 0 ? `+${formatCents(bal)}` : formatCents(bal)}
                    </span>
                  </div>
                );
              })}
            </div>
          </div>
        )}
      </main>

      {showFriendsModal && (
        <FriendManagerModal
          users={users}
          onClose={() => setShowFriendsModal(false)}
          onCreated={() => loadWorkspace()}
          onNotify={notify}
        />
      )}

      {showGroupModal && (
        <CreateGroupModal
          users={users}
          onClose={() => setShowGroupModal(false)}
          onCreated={(groupId) => loadWorkspace(groupId)}
          onNotify={notify}
        />
      )}

      <Toast toast={toast} />
    </div>
  );
}
