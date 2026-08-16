export function formatMoney(value) {
  if (value == null || value === '') return '—'
  const amount = Number(value)
  return new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD', maximumFractionDigits: 0 }).format(amount)
}

export function formatDate(value) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric', year: 'numeric' }).format(new Date(value))
}

export function formatDateTime(value) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  }).format(new Date(value))
}

export function serviceLabel(type) {
  return {
    LOGO_DESIGN: 'Logo Design',
    GRAPHIC_DESIGN: 'Graphic Design',
    WEB_DEVELOPMENT: 'Web Development',
    UI_UX_DESIGN: 'UI/UX Design',
    OTHER: 'Other',
  }[type] || type
}

export function statusLabel(status) {
  return {
    DRAFT: 'Draft',
    ANALYZED: 'Analyzed',
    NEGOTIATION: 'Negotiation',
    REJECTED: 'Rejected',
    ACTIVE: 'Active',
    COMPLETED: 'Completed',
    CANCELLED: 'Cancelled',
  }[status] || status
}

export function classificationLabel(value) {
  return {
    NORMAL_REVISION: 'Normal Revision',
    NEW_SCOPE: 'New Scope',
    REVISION_LIMIT_EXCEEDED: 'Revision Limit Reached',
    CLARIFICATION_REQUIRED: 'Clarification Required',
  }[value] || value
}

export function daysUntil(date) {
  if (!date) return null
  const diff = Math.ceil((new Date(date) - new Date()) / (1000 * 60 * 60 * 24))
  return diff
}
