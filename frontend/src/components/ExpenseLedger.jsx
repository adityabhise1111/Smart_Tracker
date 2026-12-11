import React, { useMemo, useState } from 'react';
import { Receipt, Trash2 } from 'lucide-react';
import { CATEGORY_META, formatCents } from '../utils/formatters.js';
import { trackerApi } from '../api/trackerApi.js';

export default function ExpenseLedger({ overview, onDeleted, onNotify }) {
  const [categoryFilter, setCategoryFilter] = useState('ALL');
  const [search, setSearch] = useState('');

  const usersById = useMemo(() => {
    const map = {};
    for (const m of overview.members) {
      map[m.id] = m;
    }
    return map;
  }, [overview.members]);

  const filteredExpenses = useMemo(() => {
    return (overview.expenses || []).filter((e) => {
      const catOk = categoryFilter === 'ALL' || e.category === categoryFilter;
      const searchOk =
        !search.trim() || e.description.toLowerCase().includes(search.trim().toLowerCase());
      return catOk && searchOk;
    });
  }, [overview.expenses, categoryFilter, search]);

  async function handleDelete(expense) {
    try {
      await trackerApi.deleteExpense(expense.id);
      onNotify(`Deleted "${expense.description}"`);
      await onDeleted();
    } catch (err) {
      onNotify(err.message, 'error');
    }
  }

  return (
    <div className="card">
      <div className="card-header">
        <h3>
          <Receipt size={17} color="#f59e0b" />
          Expense Ledger ({filteredExpenses.length})
        </h3>
        <div className="action-row">
          <input
            type="search"
            placeholder="Search description..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            style={{
              padding: '6px 10px',
              borderRadius: 8,
              border: '1px solid #cbd5e1',
              fontSize: '0.84rem',
            }}
          />
          <select
            value={categoryFilter}
            onChange={(e) => setCategoryFilter(e.target.value)}
            style={{
              padding: '6px 10px',
              borderRadius: 8,
              border: '1px solid #cbd5e1',
              fontSize: '0.84rem',
            }}
          >
            <option value="ALL">All Categories</option>
            {Object.entries(CATEGORY_META).map(([k, meta]) => (
              <option key={k} value={k}>
                {meta.label}
              </option>
            ))}
          </select>
        </div>
      </div>

      {filteredExpenses.length === 0 ? (
        <div className="empty-state" style={{ padding: '24px 12px' }}>
          No matching expenses yet. Click <strong>Add Expense</strong> to log one.
        </div>
      ) : (
        <div style={{ overflowX: 'auto' }}>
          <table className="expense-table">
            <thead>
              <tr>
                <th>Date</th>
                <th>Description</th>
                <th>Category</th>
                <th>Paid By</th>
                <th>Split</th>
                <th>Amount</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {filteredExpenses.map((e) => {
                const payer = usersById[e.paidByUserId]?.name || e.paidByUserId;
                const catMeta = CATEGORY_META[e.category] || CATEGORY_META.OTHER;
                return (
                  <tr key={e.id}>
                    <td style={{ whiteSpace: 'nowrap', color: '#64748b' }}>{e.expenseDate}</td>
                    <td>
                      <strong>{e.description}</strong>
                    </td>
                    <td>
                      <span
                        className="badge"
                        style={{ background: `${catMeta.color}20`, color: catMeta.color }}
                      >
                        {catMeta.label}
                      </span>
                    </td>
                    <td>{payer}</td>
                    <td>
                      <span className="badge badge-slate">
                        {e.splitType} ({e.splits?.length || 0})
                      </span>
                    </td>
                    <td>
                      <strong>{formatCents(e.amountCents, e.currency)}</strong>
                    </td>
                    <td style={{ textAlign: 'right' }}>
                      <button
                        className="btn btn-danger-ghost"
                        title="Delete expense"
                        onClick={() => handleDelete(e)}
                      >
                        <Trash2 size={15} />
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
