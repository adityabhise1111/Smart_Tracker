import React, { useEffect, useMemo, useState } from 'react';
import { PlusCircle, X } from 'lucide-react';
import { trackerApi } from '../api/trackerApi.js';
import { CATEGORY_META, dollarsToCents, formatCents } from '../utils/formatters.js';

export default function AddExpenseModal({ group, members, onClose, onCreated, onNotify }) {
  const [description, setDescription] = useState('');
  const [amountInput, setAmountInput] = useState('');
  const [category, setCategory] = useState('FOOD');
  const [paidByUserId, setPaidByUserId] = useState(members[0]?.id || '');
  const [expenseDate, setExpenseDate] = useState(new Date().toISOString().slice(0, 10));
  const [splitType, setSplitType] = useState('EQUAL');
  const [selectedIds, setSelectedIds] = useState(() => members.map((m) => m.id));
  const [exactInputs, setExactInputs] = useState({});
  const [percentInputs, setPercentInputs] = useState({});
  const [submitting, setSubmitting] = useState(false);

  const totalCents = useMemo(() => dollarsToCents(amountInput), [amountInput]);

  useEffect(() => {
    if (members.length > 0 && selectedIds.length > 0 && splitType === 'PERCENTAGE') {
      const hasAny = selectedIds.some((id) => percentInputs[id] !== undefined);
      if (!hasAny) {
        const even = (100 / selectedIds.length).toFixed(2);
        const next = {};
        selectedIds.forEach((id, idx) => {
          if (idx === selectedIds.length - 1) {
            const sumOthers = Number(even) * (selectedIds.length - 1);
            next[id] = (100 - sumOthers).toFixed(2);
          } else {
            next[id] = even;
          }
        });
        setPercentInputs(next);
      }
    }
  }, [splitType, members.length, selectedIds, percentInputs]);

  function toggleParticipant(userId) {
    setSelectedIds((prev) =>
      prev.includes(userId) ? prev.filter((id) => id !== userId) : [...prev, userId]
    );
  }

  const exactSumCents = selectedIds.reduce(
    (sum, id) => sum + dollarsToCents(exactInputs[id] || 0),
    0
  );

  const percentSum = selectedIds.reduce(
    (sum, id) => sum + (Number.parseFloat(percentInputs[id] || 0) || 0),
    0
  );

  async function handleSubmit(e) {
    e.preventDefault();
    if (totalCents <= 0) {
      onNotify('Amount must be greater than $0.00', 'error');
      return;
    }
    if (selectedIds.length === 0) {
      onNotify('Select at least one participant.', 'error');
      return;
    }

    const splits = selectedIds.map((userId) => {
      if (splitType === 'EXACT') {
        return { userId, exactAmountCents: dollarsToCents(exactInputs[userId] || 0) };
      }
      if (splitType === 'PERCENTAGE') {
        return { userId, percentage: Number.parseFloat(percentInputs[userId] || 0) };
      }
      return { userId };
    });

    setSubmitting(true);
    try {
      await trackerApi.createExpense({
        groupId: group.id,
        description: description.trim(),
        amountCents: totalCents,
        currency: 'USD',
        category,
        paidByUserId,
        splitType,
        splits,
        expenseDate,
      });
      onNotify(`Added "${description.trim()}" (${formatCents(totalCents)})`);
      await onCreated();
      onClose();
    } catch (err) {
      onNotify(err.message, 'error');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3>Add Expense to {group.name}</h3>
          <button className="btn btn-sm" onClick={onClose} aria-label="Close">
            <X size={16} />
          </button>
        </div>

        <form className="form-grid" onSubmit={handleSubmit}>
          <div className="field">
            <label>Description</label>
            <input
              type="text"
              placeholder="e.g., Sunset Cruise Tickets"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              required
            />
          </div>

          <div className="field-row">
            <div className="field">
              <label>Amount (USD)</label>
              <input
                type="number"
                step="0.01"
                min="0.01"
                placeholder="120.00"
                value={amountInput}
                onChange={(e) => setAmountInput(e.target.value)}
                required
              />
            </div>
            <div className="field">
              <label>Category</label>
              <select value={category} onChange={(e) => setCategory(e.target.value)}>
                {Object.entries(CATEGORY_META).map(([key, meta]) => (
                  <option key={key} value={key}>
                    {meta.label}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="field-row">
            <div className="field">
              <label>Paid By</label>
              <select
                value={paidByUserId}
                onChange={(e) => setPaidByUserId(e.target.value)}
                required
              >
                {members.map((m) => (
                  <option key={m.id} value={m.id}>
                    {m.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Date</label>
              <input
                type="date"
                value={expenseDate}
                onChange={(e) => setExpenseDate(e.target.value)}
                required
              />
            </div>
          </div>

          <div className="field">
            <label>Split Strategy (OOP Polymorphic Mode)</label>
            <div className="chip-grid">
              {['EQUAL', 'EXACT', 'PERCENTAGE'].map((mode) => (
                <button
                  type="button"
                  key={mode}
                  className={`chip ${splitType === mode ? 'selected' : ''}`}
                  onClick={() => setSplitType(mode)}
                >
                  {mode}
                </button>
              ))}
            </div>
          </div>

          <div className="field">
            <label>Participants ({selectedIds.length})</label>
            <div className="chip-grid">
              {members.map((m) => (
                <button
                  type="button"
                  key={m.id}
                  className={`chip ${selectedIds.includes(m.id) ? 'selected' : ''}`}
                  onClick={() => toggleParticipant(m.id)}
                >
                  {m.name}
                </button>
              ))}
            </div>
          </div>

          {selectedIds.length > 0 && (
            <div className="split-list">
              {splitType === 'EQUAL' && (
                <div style={{ fontSize: '0.86rem', color: '#334155' }}>
                  Each participant pays approx.{' '}
                  <strong>
                    {formatCents(Math.floor(totalCents / selectedIds.length))}
                  </strong>{' '}
                  ({selectedIds.length} participants)
                </div>
              )}

              {splitType === 'EXACT' && (
                <>
                  {members
                    .filter((m) => selectedIds.includes(m.id))
                    .map((m) => (
                      <div className="split-item" key={m.id}>
                        <span>{m.name}</span>
                        <input
                          type="number"
                          step="0.01"
                          min="0"
                          placeholder="0.00"
                          value={exactInputs[m.id] ?? ''}
                          onChange={(e) =>
                            setExactInputs((prev) => ({ ...prev, [m.id]: e.target.value }))
                          }
                        />
                      </div>
                    ))}
                  <div style={{ fontSize: '0.82rem', color: exactSumCents === totalCents ? '#059669' : '#dc2626' }}>
                    Allocated: {formatCents(exactSumCents)} / {formatCents(totalCents)}
                  </div>
                </>
              )}

              {splitType === 'PERCENTAGE' && (
                <>
                  {members
                    .filter((m) => selectedIds.includes(m.id))
                    .map((m) => (
                      <div className="split-item" key={m.id}>
                        <span>{m.name}</span>
                        <input
                          type="number"
                          step="0.01"
                          min="0"
                          max="100"
                          placeholder="0"
                          value={percentInputs[m.id] ?? ''}
                          onChange={(e) =>
                            setPercentInputs((prev) => ({ ...prev, [m.id]: e.target.value }))
                          }
                        />
                      </div>
                    ))}
                  <div
                    style={{
                      fontSize: '0.82rem',
                      color: Math.abs(percentSum - 100) <= 0.01 ? '#059669' : '#dc2626',
                    }}
                  >
                    Total Percentage: {percentSum.toFixed(2)}% / 100.00%
                  </div>
                </>
              )}
            </div>
          )}

          <button className="btn btn-primary" type="submit" disabled={submitting}>
            <PlusCircle size={16} />
            {submitting ? 'Saving Expense...' : 'Save Expense'}
          </button>
        </form>
      </div>
    </div>
  );
}
