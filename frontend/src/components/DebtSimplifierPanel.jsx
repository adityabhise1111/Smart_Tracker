import React, { useState } from 'react';
import { ArrowRight, CheckCircle2, Sparkles } from 'lucide-react';
import { formatCents } from '../utils/formatters.js';
import { trackerApi } from '../api/trackerApi.js';

export default function DebtSimplifierPanel({ overview, onSettled, onNotify }) {
  const [viewMode, setViewMode] = useState('simplified');
  const [settlingKey, setSettlingKey] = useState(null);

  const transfers =
    viewMode === 'simplified' ? overview.simplifiedTransfers : overview.rawPairwiseDebts;

  async function handleSettle(t) {
    const key = `${t.fromUserId}-${t.toUserId}`;
    setSettlingKey(key);
    try {
      await trackerApi.recordSettlement({
        groupId: overview.group.id,
        fromUserId: t.fromUserId,
        toUserId: t.toUserId,
        amountCents: t.amountCents,
        note: `Simplified settlement (${t.fromUserName} -> ${t.toUserName})`,
      });
      onNotify(`Settled ${formatCents(t.amountCents)} from ${t.fromUserName} to ${t.toUserName}`);
      await onSettled();
    } catch (err) {
      onNotify(err.message, 'error');
    } finally {
      setSettlingKey(null);
    }
  }

  return (
    <div className="card">
      <div className="card-header">
        <h3>
          <Sparkles size={17} color="#6366f1" />
          Greedy Debt Simplification
        </h3>
        <div className="chip-grid">
          <button
            className={`chip ${viewMode === 'simplified' ? 'selected' : ''}`}
            onClick={() => setViewMode('simplified')}
          >
            Simplified ({overview.simplifiedTransactionCount})
          </button>
          <button
            className={`chip ${viewMode === 'raw' ? 'selected' : ''}`}
            onClick={() => setViewMode('raw')}
          >
            Raw Debts ({overview.rawTransactionCount})
          </button>
        </div>
      </div>

      <div className="comparison-banner">
        <div className="stat-pill">
          <span>Raw Pairwise Debts</span>
          <strong>{overview.rawTransactionCount}</strong>
        </div>
        <div className="stat-pill">
          <span>PriorityQueue Simplified</span>
          <strong style={{ color: '#4f46e5' }}>{overview.simplifiedTransactionCount}</strong>
        </div>
        <div className="stat-pill">
          <span>Transactions Saved</span>
          <strong style={{ color: '#059669' }}>{overview.transactionsSaved}</strong>
        </div>
      </div>

      {transfers.length === 0 ? (
        <div className="balance-row" style={{ justifyContent: 'center', color: '#059669' }}>
          <CheckCircle2 size={17} style={{ marginRight: 6 }} />
          All group balances are settled!
        </div>
      ) : (
        <div className="transfer-list">
          {transfers.map((t, idx) => {
            const key = `${t.fromUserId}-${t.toUserId}`;
            return (
              <div
                className="transfer-card"
                key={`${key}-${idx}`}
                style={
                  viewMode === 'raw'
                    ? { background: '#f8fafc', borderColor: '#e2e8f0' }
                    : undefined
                }
              >
                <div className="transfer-flow">
                  <span>{t.fromUserName}</span>
                  <ArrowRight size={15} color="#6366f1" />
                  <span>{t.toUserName}</span>
                  <span className="badge badge-indigo">{formatCents(t.amountCents)}</span>
                </div>

                {viewMode === 'simplified' && (
                  <button
                    className="btn btn-sm btn-primary"
                    disabled={settlingKey === key}
                    onClick={() => handleSettle(t)}
                  >
                    {settlingKey === key ? 'Settling...' : 'Settle Up'}
                  </button>
                )}
              </div>
            );
          })}
        </div>
      )}

      {overview.settlements?.length > 0 && (
        <div style={{ marginTop: 16 }}>
          <div className="sidebar-section-title" style={{ color: '#64748b' }}>
            Recorded Settlements ({overview.settlements.length})
          </div>
          <div className="balance-list">
            {overview.settlements.slice(0, 4).map((s) => {
              const fromName =
                overview.members.find((m) => m.id === s.fromUserId)?.name || s.fromUserId;
              const toName =
                overview.members.find((m) => m.id === s.toUserId)?.name || s.toUserId;
              return (
                <div className="balance-row" key={s.id} style={{ fontSize: '0.84rem' }}>
                  <span>
                    {fromName} paid {toName}
                  </span>
                  <span className="badge badge-emerald">{formatCents(s.amountCents)}</span>
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}
