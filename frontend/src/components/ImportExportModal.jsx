import React, { useState } from 'react';
import { Download, FileSpreadsheet, FileJson, Upload, X } from 'lucide-react';
import { trackerApi } from '../api/trackerApi.js';

export default function ImportExportModal({ group, members, onClose, onImported, onNotify }) {
  const [format, setFormat] = useState('csv');
  const [file, setFile] = useState(null);
  const [uploading, setUploading] = useState(false);
  const [report, setReport] = useState(null);

  const firstEmail = members[0]?.email || 'alice@example.com';

  function downloadSampleTemplate() {
    const isCsv = format === 'csv';
    const content = isCsv
      ? `description,amount,currency,category,paidByEmail,date,splitType,splits\nTeam Lunch,48.00,USD,FOOD,${firstEmail},${new Date().toISOString().slice(0, 10)},EQUAL,ALL\n`
      : JSON.stringify(
          [
            {
              description: 'Team Lunch',
              amount: '48.00',
              currency: 'USD',
              category: 'FOOD',
              paidByEmail: firstEmail,
              date: new Date().toISOString().slice(0, 10),
              splitType: 'EQUAL',
            },
          ],
          null,
          2
        );
    const blob = new Blob([content], { type: isCsv ? 'text/csv' : 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `sample-expenses.${format}`;
    a.click();
    URL.revokeObjectURL(url);
  }

  async function handleImport(e) {
    e.preventDefault();
    if (!file) {
      onNotify('Choose a CSV or JSON file to import.', 'error');
      return;
    }
    setUploading(true);
    try {
      const result = await trackerApi.importExpensesFile(group.id, format, file);
      setReport(result);
      onNotify(`Imported ${result.importedCount} expense(s), skipped ${result.skippedCount}.`);
      if (result.importedCount > 0) {
        await onImported();
      }
    } catch (err) {
      onNotify(err.message, 'error');
    } finally {
      setUploading(false);
    }
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3>File I/O — CSV &amp; JSON ({group.name})</h3>
          <button className="btn btn-sm" onClick={onClose} aria-label="Close">
            <X size={16} />
          </button>
        </div>

        <div className="form-grid">
          <div>
            <div className="sidebar-section-title" style={{ color: '#64748b' }}>
              Export Group Data
            </div>
            <div className="action-row">
              <a
                className="btn"
                href={trackerApi.getExportUrl(group.id, 'expenses-csv')}
                download
              >
                <FileSpreadsheet size={16} color="#059669" />
                Expenses CSV
              </a>
              <a
                className="btn"
                href={trackerApi.getExportUrl(group.id, 'debts-csv')}
                download
              >
                <Download size={16} color="#6366f1" />
                Simplified Debts CSV
              </a>
              <a
                className="btn"
                href={trackerApi.getExportUrl(group.id, 'report-json')}
                download
              >
                <FileJson size={16} color="#f59e0b" />
                Full Report JSON
              </a>
            </div>
          </div>

          <hr style={{ border: 'none', borderTop: '1px solid #e2e8f0', width: '100%' }} />

          <form className="form-grid" onSubmit={handleImport}>
            <div className="sidebar-section-title" style={{ color: '#64748b', marginBottom: 0 }}>
              Import Expenses from File
            </div>

            <div className="field-row">
              <div className="field">
                <label>File Format</label>
                <div className="chip-grid">
                  {['csv', 'json'].map((fmt) => (
                    <button
                      type="button"
                      key={fmt}
                      className={`chip ${format === fmt ? 'selected' : ''}`}
                      onClick={() => {
                        setFormat(fmt);
                        setFile(null);
                      }}
                    >
                      {fmt.toUpperCase()}
                    </button>
                  ))}
                </div>
              </div>
              <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
                <button
                  type="button"
                  className="btn btn-sm"
                  onClick={downloadSampleTemplate}
                >
                  <Download size={14} /> Sample .{format}
                </button>
              </div>
            </div>

            <div className="field">
              <label>Select .{format.toUpperCase()} File</label>
              <input
                type="file"
                accept={format === 'csv' ? '.csv,text/csv' : '.json,application/json'}
                onChange={(e) => setFile(e.target.files?.[0] || null)}
              />
            </div>

            <button className="btn btn-indigo" type="submit" disabled={uploading || !file}>
              <Upload size={16} />
              {uploading ? 'Importing...' : `Import ${format.toUpperCase()} Expenses`}
            </button>
          </form>

          {report && (
            <div className="split-list">
              <div style={{ fontWeight: 600 }}>
                Import Summary: {report.importedCount} imported, {report.skippedCount} skipped
              </div>
              {report.errors?.length > 0 && (
                <ul style={{ margin: 0, paddingLeft: 18, color: '#dc2626', fontSize: '0.82rem' }}>
                  {report.errors.map((err, i) => (
                    <li key={i}>{err}</li>
                  ))}
                </ul>
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
