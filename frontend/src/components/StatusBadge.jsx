import { classificationLabel, daysUntil, deadlinePriority, displayStatus, formatDate, formatRemaining, priorityLabel, statusLabel } from '../lib/format'

const badgeBase = 'inline-flex items-center rounded-md px-2 py-0.5 text-xs font-medium'

const statusStyles = {
  DRAFT: 'bg-brand-canvas text-brand-ink',
  ANALYZED: 'bg-brand-teal/10 text-brand-ink',
  NEGOTIATION: 'bg-brand-gold/15 text-brand-ink',
  REJECTED: 'bg-red-50 text-red-800',
  ACTIVE: 'bg-brand-teal/10 text-brand-ink',
  COMPLETED: 'bg-brand-canvas text-brand-ink/80',
  CANCELLED: 'bg-brand-canvas text-brand-ink/70',
  OVERDUE: 'bg-red-50 text-red-800',
  DUE_TODAY: 'bg-brand-gold/15 text-brand-ink',
}

const classStyles = {
  NORMAL_REVISION: 'bg-brand-teal/10 text-brand-ink',
  NEW_SCOPE: 'bg-brand-gold/15 text-brand-ink',
  REVISION_LIMIT_EXCEEDED: 'bg-red-50 text-red-800',
  CLARIFICATION_REQUIRED: 'bg-brand-canvas text-brand-ink',
}

const priorityStyles = {
  CRITICAL: 'bg-red-50 text-red-800',
  HIGH: 'bg-brand-gold/15 text-brand-ink',
  MEDIUM: 'bg-brand-teal/10 text-brand-ink',
  LOW: 'bg-brand-canvas text-brand-ink/80',
}

export function StatusBadge({ status, deadline }) {
  const resolved = deadline !== undefined ? displayStatus(status, deadline) : status
  return (
    <span className={`${badgeBase} ${statusStyles[resolved] || 'bg-brand-canvas text-brand-ink'}`}>
      {statusLabel(resolved)}
    </span>
  )
}

export function PriorityBadge({ deadline, priority }) {
  const value = priority || deadlinePriority(deadline)
  return (
    <span className={`${badgeBase} ${priorityStyles[value] || 'bg-brand-canvas text-brand-ink'}`}>
      {priorityLabel(value)}
    </span>
  )
}

export function DeadlineCell({ deadline }) {
  const days = daysUntil(deadline)
  const remainClass =
    days == null
      ? 'text-brand-ink/65'
      : days < 0
        ? 'text-red-800'
        : days <= 1
          ? 'font-medium text-brand-ink'
          : 'text-brand-ink/65'
  return (
    <div>
      <div className="text-sm text-brand-ink">{formatDate(deadline)}</div>
      <div className={`mt-0.5 text-xs ${remainClass}`}>{formatRemaining(deadline)}</div>
    </div>
  )
}

export function ClassificationBadge({ value }) {
  return (
    <span className={`${badgeBase} ${classStyles[value] || 'bg-brand-canvas text-brand-ink'}`}>
      {classificationLabel(value)}
    </span>
  )
}

export function RecommendationBadge({ value }) {
  const styles = {
    ACCEPT: 'bg-brand-teal/10 text-brand-ink',
    NEGOTIATE: 'bg-brand-gold/15 text-brand-ink',
    REJECT: 'bg-red-50 text-red-800',
    ACCEPT_ADDITIONAL_SCOPE: 'bg-brand-teal/10 text-brand-ink',
    NEGOTIATE_ADDITIONAL_SCOPE: 'bg-brand-gold/15 text-brand-ink',
    DECLINE_ADDITIONAL_SCOPE: 'bg-red-50 text-red-800',
  }
  const labels = {
    ACCEPT: 'Accept',
    NEGOTIATE: 'Negotiate',
    REJECT: 'Reject',
    ACCEPT_ADDITIONAL_SCOPE: 'Accept additional scope',
    NEGOTIATE_ADDITIONAL_SCOPE: 'Negotiate additional scope',
    DECLINE_ADDITIONAL_SCOPE: 'Decline additional scope',
  }
  return (
    <span className={`${badgeBase} ${styles[value] || 'bg-brand-canvas text-brand-ink'}`}>
      {labels[value] || value}
    </span>
  )
}
