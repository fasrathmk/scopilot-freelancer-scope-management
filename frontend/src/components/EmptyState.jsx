export default function EmptyState({ title, description, action }) {
  return (
    <div className="rounded-card border border-dashed border-brand-ink/15 bg-white px-6 py-12 text-center">
      <h2 className="text-base font-medium text-brand-ink">{title}</h2>
      {description ? <p className="mx-auto mt-2 max-w-md text-sm text-brand-ink/65">{description}</p> : null}
      {action ? <div className="mt-4">{action}</div> : null}
    </div>
  )
}
