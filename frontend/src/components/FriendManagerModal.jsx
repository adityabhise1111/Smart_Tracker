import React, { useState } from 'react';
import { UserPlus, X } from 'lucide-react';
import { trackerApi } from '../api/trackerApi.js';
import { getInitials } from '../utils/formatters.js';

export default function FriendManagerModal({ users, onClose, onCreated, onNotify }) {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault();
    if (!name.trim() || !email.trim()) return;
    setSubmitting(true);
    try {
      await trackerApi.createUser({ name: name.trim(), email: email.trim() });
      setName('');
      setEmail('');
      onNotify('Friend added successfully!');
      await onCreated();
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
          <h3>Friends Directory ({users.length})</h3>
          <button className="btn btn-sm" onClick={onClose} aria-label="Close">
            <X size={16} />
          </button>
        </div>

        <form className="form-grid" onSubmit={handleSubmit}>
          <div className="field-row">
            <div className="field">
              <label>Friend Name</label>
              <input
                type="text"
                placeholder="e.g., Priya"
                value={name}
                onChange={(e) => setName(e.target.value)}
                required
              />
            </div>
            <div className="field">
              <label>Email</label>
              <input
                type="email"
                placeholder="priya@example.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>
          </div>

          <button className="btn btn-primary" type="submit" disabled={submitting}>
            <UserPlus size={16} />
            {submitting ? 'Adding...' : 'Add Friend'}
          </button>
        </form>

        <div style={{ marginTop: 20 }}>
          <div className="sidebar-section-title" style={{ color: '#64748b' }}>
            Registered Friends
          </div>
          {users.length === 0 ? (
            <p style={{ color: '#64748b', fontSize: '0.88rem' }}>
              No friends added yet. Add friends above or load Demo Data.
            </p>
          ) : (
            <div className="balance-list">
              {users.map((u) => (
                <div className="balance-row" key={u.id}>
                  <div className="balance-user">
                    <div className="avatar" style={{ background: u.avatarColor || '#10b981' }}>
                      {getInitials(u.name)}
                    </div>
                    <div>
                      <div style={{ fontWeight: 600 }}>{u.name}</div>
                      <div style={{ fontSize: '0.78rem', color: '#64748b' }}>{u.email}</div>
                    </div>
                  </div>
                  <span className="badge badge-slate">{u.id}</span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
