import { classificationLabel, statusLabel } from '../lib/format'

const statusStyles = {
  DRAFT: 'bg-slate-100 text-slate-700',
  ANALYZED: 'bg-indigo-50 text-indigo-800',
  NEGOTIATION: 'bg-amber-50 text-amber-800',
  REJECTED: 'bg-red-50 text-red-700',
  ACTIVE: 'bg-emerald-50 text-emerald-800',
  COMPLETED: 'bg-slate-100 text-slate-700',
  CANCELLED: 'bg-slate-100 text-slate-600',
}

const classStyles = {
  NORMAL_REVISION: 'bg-emerald-50 text-emerald-800',
  NEW_SCOPE: 'bg-amber-50 text-amber-800',
  REVISION_LIMIT_EXCEEDED: 'bg-red-50 text-red-700',
  CLARIFICATION_REQUIRED: 'bg-slate-100 text-slate-700',
}

export function StatusBadge({ status }) {
  return (
    <span className={`inline-flex rounded px-2 py-0.5 text-xs font-medium ${statusStyles[status] || 'bg-slate-100 text-slate-700'}`}>
      {statusLabel(status)}
    </span>
  )
}

export function ClassificationBadge({ value }) {
  return (
    <span className={`inline-flex rounded px-2 py-0.5 text-xs font-medium ${classStyles[value] || 'bg-slate-100 text-slate-700'}`}>
      {classificationLabel(value)}
    </span>
  )
}

export function RecommendationBadge({ value }) {
  const styles = {
    ACCEPT: 'bg-emerald-50 text-emerald-800',
    NEGOTIATE: 'bg-amber-50 text-amber-800',
    REJECT: 'bg-red-50 text-red-700',
    ACCEPT_ADDITIONAL_SCOPE: 'bg-emerald-50 text-emerald-800',
    NEGOTIATE_ADDITIONAL_SCOPE: 'bg-amber-50 text-amber-800',
    DECLINE_ADDITIONAL_SCOPE: 'bg-red-50 text-red-700',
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
    <span className={`inline-flex rounded px-2 py-0.5 text-xs font-medium ${styles[value] || 'bg-slate-100 text-slate-700'}`}>
      {labels[value] || value}
    </span>
  )
}
