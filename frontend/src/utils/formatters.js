export const CATEGORY_META = {
  FOOD: { label: 'Food & Dining', color: '#f59e0b' },
  TRAVEL: { label: 'Travel & Transit', color: '#3b82f6' },
  STAY: { label: 'Stay & Lodging', color: '#8b5cf6' },
  UTILITIES: { label: 'Utilities', color: '#06b6d4' },
  ENTERTAINMENT: { label: 'Entertainment', color: '#ec4899' },
  SHOPPING: { label: 'Shopping', color: '#14b8a6' },
  OTHER: { label: 'Other', color: '#64748b' },
};

export function formatCents(cents = 0, currency = 'USD') {
  const value = (Number(cents) || 0) / 100;
  try {
    return new Intl.NumberFormat('en-US', {
      style: 'currency',
      currency,
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    }).format(value);
  } catch {
    return `$${value.toFixed(2)}`;
  }
}

export function dollarsToCents(input) {
  const parsed = Number.parseFloat(String(input ?? '').trim());
  if (!Number.isFinite(parsed)) return 0;
  return Math.round(parsed * 100);
}

export function centsToDecimal(cents = 0) {
  return ((Number(cents) || 0) / 100).toFixed(2);
}

export function getInitials(name = '?') {
  return name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() || '')
    .join('') || '?';
}
