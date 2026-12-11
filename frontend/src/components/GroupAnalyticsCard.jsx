import React from 'react';
import { BarChart3, Award } from 'lucide-react';
import { CATEGORY_META, formatCents } from '../utils/formatters.js';

export default function GroupAnalyticsCard({ overview }) {
  const entries = Object.entries(overview.categoryTotals || {}).sort((a, b) => b[1] - a[1]);
  const maxCategory = entries.length > 0 ? entries[0][1] : 1;

  return (
    <div className="card">
      <div className="card-header">
        <h3>
          <BarChart3 size={17} color="#10b981" />
          Spending Analytics
        </h3>
        <span className="badge badge-slate">{formatCents(overview.totalSpentCents)} total</span>
      </div>

      {entries.length === 0 ? (
        <p style={{ color: '#64748b', fontSize: '0.88rem' }}>
          Add expenses to see category breakdowns.
        </p>
      ) : (
        entries.map(([cat, amount]) => {
          const meta = CATEGORY_META[cat] || CATEGORY_META.OTHER;
          const pct = Math.round((amount / Math.max(1, overview.totalSpentCents)) * 100);
          const width = Math.max(6, Math.round((amount / Math.max(1, maxCategory)) * 100));
          return (
            <div className="bar-row" key={cat}>
              <div className="bar-label">
                <span>{meta.label}</span>
                <strong>
                  {formatCents(amount)} ({pct}%)
                </strong>
              </div>
              <div className="bar-track">
                <div
                  className="bar-fill"
                  style={{ width: `${width}%`, background: meta.color }}
                />
              </div>
            </div>
          );
        })
      )}

      {overview.topSpenders?.length > 0 && (
        <div style={{ marginTop: 18 }}>
          <div className="sidebar-section-title" style={{ color: '#64748b' }}>
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
              <Award size={14} /> Top Payers (PriorityQueue Rank)
            </span>
          </div>
          <div className="balance-list">
            {overview.topSpenders.map((sp, idx) => (
              <div className="balance-row" key={sp.userId}>
                <span>
                  #{idx + 1} {sp.userName}
                </span>
                <strong>{formatCents(sp.totalPaidCents)}</strong>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
