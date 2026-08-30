export default function WorkloadBar({ value, label = 'Workload' }) {
  const raw = Math.max(0, Number(value) || 0)
  const width = Math.min(100, raw)
  const tone = raw >= 100 ? 'bg-red-700' : raw >= 85 ? 'bg-brand-gold' : 'bg-brand-teal'
  return (
    <div>
      <div className="mb-1.5 flex items-center justify-between text-sm">
        <span className="text-brand-ink/70">{label}</span>
        <span className="font-semibold tabular-nums text-brand-ink">{raw.toFixed(0)}%</span>
      </div>
      <div className="h-2.5 overflow-hidden rounded-full bg-brand-ink/10" role="progressbar" aria-label={label} aria-valuenow={Math.round(raw)} aria-valuemin={0} aria-valuemax={100}>
        <div className={`h-full rounded-full ${tone}`} style={{ width: `${width}%` }} />
      </div>
    </div>
  )
}
