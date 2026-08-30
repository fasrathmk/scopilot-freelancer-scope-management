export default function PageHeader({ title, description, actions }) {
  return (
    <div className="mb-7 flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-brand-ink">{title}</h1>
        {description ? <p className="mt-1.5 max-w-2xl text-sm leading-6 text-brand-ink/65">{description}</p> : null}
      </div>
      {actions ? <div className="flex flex-wrap items-center gap-2">{actions}</div> : null}
    </div>
  )
}

export function SectionTitle({ children, accent = 'teal' }) {
  return (
    <h2 className="section-title">
      <span className={`h-4 w-0.5 rounded-full ${accent === 'gold' ? 'bg-brand-gold' : 'bg-brand-teal'}`} aria-hidden="true" />
      {children}
    </h2>
  )
}
