export default function WorkloadBar({ value, label = 'Workload' }) {
  const raw = Math.max(0, Number(value) || 0)
  const width = Math.min(100, raw)
  const tone = raw >= 100 ? 'bg-red-600' : raw >= 85 ? 'bg-amber-500' : 'bg-accent'
  return (
    <div>
      <div className="mb-1 flex items-center justify-between text-sm">
        <span className="text-slate-600">{label}</span>
        <span className="font-medium text-slate-900">{raw.toFixed(0)}%</span>
      </div>
      <div className="h-2 rounded-full bg-slate-200">
        <div className={`h-2 rounded-full ${tone}`} style={{ width: `${width}%` }} />
      </div>
    </div>
  )
}
