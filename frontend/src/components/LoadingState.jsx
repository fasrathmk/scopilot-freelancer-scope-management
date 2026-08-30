export default function LoadingState({ label = 'Loading…' }) {
  return (
    <div className="flex items-center gap-3 py-10 text-sm text-brand-ink/65">
      <span className="inline-block h-4 w-4 animate-spin rounded-full border-2 border-brand-ink/15 border-t-brand-teal" />
      {label}
    </div>
  )
}
