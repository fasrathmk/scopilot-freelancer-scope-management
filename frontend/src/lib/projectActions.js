export function canDecide(status) {
  return status === 'ANALYZED' || status === 'NEGOTIATION'
}

export function canAnalyzeRequest(status) {
  return status === 'ACTIVE'
}

export function canViewScope(status) {
  return ['ACTIVE', 'COMPLETED', 'CANCELLED'].includes(status)
}

export function canComplete(status) {
  return status === 'ACTIVE'
}

export function canCancel(status) {
  return status === 'ACTIVE'
}

export function canDelete() {
  return true
}

export function revisionUsage(used, limit, unlimited) {
  const count = used ?? 0
  if (unlimited) return `${count} / Unlimited`
  return `${count} / ${limit ?? '—'}`
}

export function revisionLimitLabel(limit, unlimited) {
  return unlimited ? 'Unlimited' : limit ?? '—'
}
