import { formatDate, formatMoney, formatRemaining } from '../lib/format'

function ItemGroup({ title, items }) {
  if (!items?.length) return null
  return (
    <div>
      <h3 className="text-xs font-semibold uppercase tracking-wide text-brand-ink/65">{title}</h3>
      <ul className="mt-2 space-y-1 text-sm text-brand-ink">
        {items.map((item) => (
          <li key={`${title}-${item.id || item.description}`}>• {item.description}</li>
        ))}
      </ul>
    </div>
  )
}

export default function ScopeDnaView({ scope, compact = false }) {
  if (!scope?.current) {
    return <p className="text-sm text-brand-ink/65">ScopeDNA has not been created yet. Accept the project to lock V1.</p>
  }

  const current = scope.current
  const requirements = current.items?.filter((item) => item.itemType === 'REQUIREMENT') || []
  const deliverables = current.items?.filter((item) => item.itemType === 'DELIVERABLE') || []
  const formats = current.items?.filter((item) => item.itemType === 'FILE_FORMAT') || []
  const concepts = current.items?.filter((item) => item.itemType === 'CONCEPT') || []
  const other = current.items?.filter((item) => item.itemType === 'OTHER') || []

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="text-xs font-medium uppercase tracking-wide text-brand-ink/65">Structured scope</p>
          <h2 className="text-lg font-semibold text-brand-ink">{current.label}</h2>
          <p className="text-sm text-brand-ink/65">{scope.projectTitle}</p>
          {scope.projectStatus === 'CANCELLED' ? (
            <p className="mt-1 text-xs font-medium text-brand-ink/65">Order Cancelled</p>
          ) : null}
        </div>
        <div className="grid grid-cols-2 gap-x-8 gap-y-1 text-sm sm:grid-cols-4">
          <div>
            <div className="text-brand-ink/65">Budget</div>
            <div className="font-medium">{formatMoney(current.budget)}</div>
          </div>
          <div>
            <div className="text-brand-ink/65">Deadline</div>
            <div className="font-medium">{formatDate(current.deadline)}</div>
            <div className="text-xs text-brand-ink/65">{formatRemaining(current.deadline)}</div>
          </div>
          <div>
            <div className="text-brand-ink/65">Revision limit</div>
            <div className="font-medium">{current.unlimitedRevisions ? 'Unlimited' : current.revisionLimit ?? '—'}</div>
          </div>
          <div>
            <div className="text-brand-ink/65">Concepts</div>
            <div className="font-medium">{current.conceptLimit ?? '—'}</div>
          </div>
        </div>
      </div>

      <div className={`grid gap-6 ${compact ? 'md:grid-cols-2' : 'md:grid-cols-3'}`}>
        <ItemGroup title="Requirements" items={requirements} />
        <ItemGroup title="Deliverables" items={deliverables} />
        <ItemGroup title="File formats" items={formats} />
        <ItemGroup title="Concepts" items={concepts} />
        <ItemGroup title="Agreed notes" items={other} />
      </div>

      {!compact && scope.history?.length > 1 ? (
        <div className="border-t border-brand-ink/10 pt-5">
          <h3 className="text-sm font-semibold text-brand-ink">Version history</h3>
          <div className="mt-3 space-y-3">
            {scope.history.map((version) => (
              <div key={version.id} className="rounded-md border border-brand-ink/10 p-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="text-sm font-medium">{version.label}</span>
                  <span className="text-xs text-brand-ink/65">{formatDate(version.createdAt)}</span>
                </div>
                <p className="mt-1 text-sm text-brand-ink/70">{version.reasonForChange}</p>
                {version.addedItems?.length ? (
                  <p className="mt-2 text-sm text-brand-ink/80">Added: {version.addedItems.join('; ')}</p>
                ) : null}
                {version.removedItems?.length ? (
                  <p className="text-sm text-brand-ink/80">Removed: {version.removedItems.join('; ')}</p>
                ) : null}
              </div>
            ))}
          </div>
        </div>
      ) : null}
    </div>
  )
}
