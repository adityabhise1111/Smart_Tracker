import React, { useState } from 'react';
import { FolderPlus, X } from 'lucide-react';
import { trackerApi } from '../api/trackerApi.js';

export default function CreateGroupModal({ users, onClose, onCreated, onNotify }) {
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [selectedIds, setSelectedIds] = useState(() => users.map((u) => u.id));
  const [submitting, setSubmitting] = useState(false);

  function toggleMember(id) {
    setSelectedIds((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]
    );
  }

  async function handleSubmit(e) {
    e.preventDefault();
    if (!name.trim()) return;
    setSubmitting(true);
    try {
      const created = await trackerApi.createGroup({
        name: name.trim(),
        description: description.trim(),
        memberIds: selectedIds,
      });
      onNotify(`Created group "${created.name}"`);
      await onCreated(created.id);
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
          <h3>Create Expense Group</h3>
          <button className="btn btn-sm" onClick={onClose} aria-label="Close">
            <X size={16} />
          </button>
        </div>

        <form className="form-grid" onSubmit={handleSubmit}>
          <div className="field">
            <label>Group Name</label>
            <input
              type="text"
              placeholder="e.g., Manali Road Trip"
              value={name}
              onChange={(e) => setName(e.target.value)}
              required
            />
          </div>

          <div className="field">
            <label>Description (Optional)</label>
            <input
              type="text"
              placeholder="Shared stay, food, and cab expenses"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
            />
          </div>

          <div className="field">
            <label>Select Members ({selectedIds.length} chosen)</label>
            {users.length === 0 ? (
              <p style={{ color: '#64748b', fontSize: '0.85rem' }}>
                Add friends first before assigning members.
              </p>
            ) : (
              <div className="chip-grid">
                {users.map((u) => (
                  <button
                    type="button"
                    key={u.id}
                    className={`chip ${selectedIds.includes(u.id) ? 'selected' : ''}`}
                    onClick={() => toggleMember(u.id)}
                  >
                    {u.name}
                  </button>
                ))}
              </div>
            )}
          </div>

          <button className="btn btn-primary" type="submit" disabled={submitting}>
            <FolderPlus size={16} />
            {submitting ? 'Creating...' : 'Create Group'}
          </button>
        </form>
      </div>
    </div>
  );
}
