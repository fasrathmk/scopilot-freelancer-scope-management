const DATE_ONLY = /^(\d{4})-(\d{2})-(\d{2})/

function toLocalDate(value) {
  if (!value) return null
  if (typeof value === 'string') {
    const match = value.slice(0, 10).match(DATE_ONLY)
    if (match) {
      return new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3]))
    }
  }
  const date = value instanceof Date ? value : new Date(value)
  if (Number.isNaN(date.getTime())) return null
  return new Date(date.getFullYear(), date.getMonth(), date.getDate())
}

function startOfToday() {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return today
}

export function formatMoney(value) {
  if (value == null || value === '') return '—'
  const amount = Number(value)
  return new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD', maximumFractionDigits: 0 }).format(amount)
}

export function formatDate(value) {
  if (!value) return '—'
  const date =
    typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value) ? toLocalDate(value) : new Date(value)
  if (!date || Number.isNaN(date.getTime())) return '—'
  return new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric', year: 'numeric' }).format(date)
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
    OVERDUE: 'Overdue',
    DUE_TODAY: 'Due Today',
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

/** Calendar days from today to the deadline. Negative when overdue. */
export function daysUntil(date) {
  const target = toLocalDate(date)
  if (!target) return null
  return Math.round((target.getTime() - startOfToday().getTime()) / (1000 * 60 * 60 * 24))
}

export function formatRemaining(date) {
  const days = daysUntil(date)
  if (days == null) return '—'
  if (days < 0) {
    const overdue = Math.abs(days)
    return overdue === 1 ? '1 day overdue' : `${overdue} days overdue`
  }
  if (days === 0) return 'Due today'
  if (days === 1) return '1 day left'
  return `${days} days left`
}

export function displayStatus(projectStatus, deadline) {
  if (projectStatus !== 'ACTIVE') return projectStatus
  const days = daysUntil(deadline)
  if (days == null) return 'ACTIVE'
  if (days < 0) return 'OVERDUE'
  if (days === 0) return 'DUE_TODAY'
  return 'ACTIVE'
}

export function deadlinePriority(deadline) {
  const days = daysUntil(deadline)
  if (days == null) return 'LOW'
  if (days < 0) return 'CRITICAL'
  if (days <= 1) return 'HIGH'
  if (days <= 3) return 'MEDIUM'
  return 'LOW'
}

export function priorityLabel(priority) {
  return {
    CRITICAL: 'Critical',
    HIGH: 'High',
    MEDIUM: 'Medium',
    LOW: 'Low',
  }[priority] || priority
}
