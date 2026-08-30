import { useMemo, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { analyzeProject, createProject, decideProject } from '../api/projects'
import PageHeader, { SectionTitle } from '../components/PageHeader'
import WorkloadBar from '../components/WorkloadBar'
import { RecommendationBadge } from '../components/StatusBadge'
import ConfirmModal from '../components/ConfirmModal'
import { useToast } from '../components/Toast'
import { formatRemaining } from '../lib/format'

const emptyForm = {
  title: '',
  clientName: '',
  serviceType: 'LOGO_DESIGN',
  originalBrief: '',
  budget: '',
  deadline: '',
  revisionLimit: '3',
  conceptLimit: 2,
  expectedDeliverables: '',
  notes: '',
}

function defaultDeadline() {
  const date = new Date()
  date.setDate(date.getDate() + 4)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

export default function NewProject() {
  const toast = useToast()
  const navigate = useNavigate()
  const [form, setForm] = useState({ ...emptyForm, deadline: defaultDeadline() })
  const [errors, setErrors] = useState({})
  const [saving, setSaving] = useState(false)
  const [deciding, setDeciding] = useState('')
  const [result, setResult] = useState(null)
  const [confirmReject, setConfirmReject] = useState(false)

  const update = (field, value) => setForm((current) => ({ ...current, [field]: value }))

  const validate = () => {
    const next = {}
    if (!form.title.trim()) next.title = 'Title is required'
    if (!form.clientName.trim()) next.clientName = 'Client name is required'
    if (!form.originalBrief.trim()) next.originalBrief = 'Paste the client brief'
    if (!form.budget || Number(form.budget) < 0) next.budget = 'Enter a budget'
    if (!form.deadline) next.deadline = 'Enter a deadline'
    if (!form.revisionLimit) next.revisionLimit = 'Choose allowed revisions'
    setErrors(next)
    return Object.keys(next).length === 0
  }

  async function onAnalyze(event) {
    event.preventDefault()
    if (!validate()) return
    setSaving(true)
    try {
      const unlimited = form.revisionLimit === 'UNLIMITED'
      const created = await createProject({
        ...form,
        budget: Number(form.budget),
        unlimitedRevisions: unlimited,
        revisionLimit: unlimited ? null : Number(form.revisionLimit),
        conceptLimit: form.conceptLimit === '' ? 2 : Number(form.conceptLimit),
      })
      const analyzed = await analyzeProject(created.id)
      setResult(analyzed)
      toast.show('Brief analyzed and compared against current workload.', 'success')
    } catch (err) {
      toast.show(err.message, 'error')
    } finally {
      setSaving(false)
    }
  }

  async function onDecide(decision) {
    if (!result) return
    setDeciding(decision)
    try {
      const project = await decideProject(result.projectId, decision)
      toast.show(
        decision === 'ACCEPT'
          ? 'Project accepted successfully.'
          : decision === 'NEGOTIATE'
            ? 'Project moved to negotiation.'
            : 'Project rejected.',
        'success',
      )
      navigate(`/projects/${project.id}`)
    } catch (err) {
      toast.show(err.message, 'error')
    } finally {
      setDeciding('')
    }
  }

  const feasibility = result?.feasibility
  const brief = result?.brief
  const canDecide = useMemo(() => Boolean(result), [result])

  return (
    <div>
      <PageHeader
        title="New project"
        description="Paste a client brief from anywhere. The brief is structured and workload impact is simulated before you accept."
      />

      <form onSubmit={onAnalyze} className="grid gap-6 lg:grid-cols-[minmax(0,1.1fr)_minmax(0,0.9fr)]">
        <section className="card space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="label">Project title</label>
              <input className="input" value={form.title} onChange={(e) => update('title', e.target.value)} />
              {errors.title ? <p className="mt-1 text-xs text-red-700">{errors.title}</p> : null}
            </div>
            <div>
              <label className="label">Client name</label>
              <input className="input" value={form.clientName} onChange={(e) => update('clientName', e.target.value)} />
              {errors.clientName ? <p className="mt-1 text-xs text-red-700">{errors.clientName}</p> : null}
            </div>
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="label">Service type</label>
              <select className="input" value={form.serviceType} onChange={(e) => update('serviceType', e.target.value)}>
                <option value="LOGO_DESIGN">Logo Design</option>
                <option value="GRAPHIC_DESIGN">Graphic Design</option>
                <option value="WEB_DEVELOPMENT">Web Development</option>
                <option value="UI_UX_DESIGN">UI/UX Design</option>
                <option value="OTHER">Other</option>
              </select>
            </div>
            <div>
              <label className="label">Budget (USD)</label>
              <input className="input" type="number" min="0" value={form.budget} onChange={(e) => update('budget', e.target.value)} />
              {errors.budget ? <p className="mt-1 text-xs text-red-700">{errors.budget}</p> : null}
            </div>
          </div>
          <div>
            <label className="label">Client brief / requirements</label>
            <textarea
              className="input min-h-40"
              value={form.originalBrief}
              onChange={(e) => update('originalBrief', e.target.value)}
              placeholder="Paste the request from email, Fiverr, Upwork, WhatsApp, or a direct client."
            />
            {errors.originalBrief ? <p className="mt-1 text-xs text-red-700">{errors.originalBrief}</p> : null}
          </div>
          <div className="grid gap-4 sm:grid-cols-3">
            <div>
              <label className="label">Deadline</label>
              <input className="input" type="date" value={form.deadline} onChange={(e) => update('deadline', e.target.value)} />
              {form.deadline ? <p className="mt-1 text-xs text-brand-ink/65">{formatRemaining(form.deadline)}</p> : null}
              {errors.deadline ? <p className="mt-1 text-xs text-red-700">{errors.deadline}</p> : null}
            </div>
            <div>
              <label className="label">Allowed revisions</label>
              <select className="input" value={form.revisionLimit} onChange={(e) => update('revisionLimit', e.target.value)}>
                {[1, 2, 3, 4, 5, 6, 7, 8, 9, 10].map((count) => (
                  <option key={count} value={String(count)}>
                    {count} {count === 1 ? 'Revision' : 'Revisions'}
                  </option>
                ))}
                <option value="UNLIMITED">Unlimited</option>
              </select>
            </div>
            <div>
              <label className="label">Concept / variation limit</label>
              <input className="input" type="number" min="0" value={form.conceptLimit} onChange={(e) => update('conceptLimit', e.target.value)} />
            </div>
          </div>
          <div>
            <label className="label">Expected deliverables</label>
            <input
              className="input"
              value={form.expectedDeliverables}
              onChange={(e) => update('expectedDeliverables', e.target.value)}
              placeholder="PNG, JPG, SVG"
            />
          </div>
          <div>
            <label className="label">Optional notes</label>
            <textarea className="input min-h-20" value={form.notes} onChange={(e) => update('notes', e.target.value)} />
          </div>
          <button type="submit" className="btn-primary" disabled={saving}>
            {saving ? 'Analyzing brief…' : 'Analyze Brief'}
          </button>
        </section>

        <aside className="space-y-4">
          {brief ? (
            <section className="card space-y-3">
              <SectionTitle>Brief analysis</SectionTitle>
              {brief.warning ? <p className="rounded-lg bg-brand-gold/15 px-3 py-2 text-xs text-brand-ink">{brief.warning}</p> : null}
              <p className="text-sm text-brand-ink/80">{brief.summary}</p>
              <Meta label="Complexity" value={brief.complexity} />
              <Meta label="Estimated hours" value={`${brief.adjustedEstimatedHours ?? brief.estimatedHours}h`} />
              <Meta label="Budget" value={brief.budgetAssessment} />
              <Meta label="Deadline" value={brief.deadlineAssessment} />
              <List title="Requirements" items={brief.requirements} />
              <List title="Deliverables" items={brief.deliverables} />
              <List title="Missing information" items={brief.missingInformation} />
            </section>
          ) : (
            <section className="card">
              <SectionTitle>What happens next</SectionTitle>
              <p className="mt-2 text-sm text-brand-ink/70">
                The backend extracts structured requirements, then the Digital Twin scores feasibility using workload, deadline, skill match, budget, and complexity. You make the final decision.
              </p>
            </section>
          )}

          {feasibility ? (
            <section className="card space-y-3">
              <div className="flex items-center justify-between">
                <SectionTitle>Digital Twin feasibility</SectionTitle>
                <RecommendationBadge value={feasibility.recommendation} />
              </div>
              <div className="text-3xl font-semibold">{feasibility.score}</div>
              <p className="text-xs text-brand-ink/65">Score 80–100 accept · 50–79 negotiate · 0–49 reject</p>
              <WorkloadBar value={feasibility.currentWorkload} label="Current workload" />
              <WorkloadBar value={feasibility.projectedWorkload} label="Projected if accepted" />
              <Meta label="Estimated hours" value={`${feasibility.estimatedHours}h`} />
              <List title="Risks" items={feasibility.risks} />
              <List title="Negotiation points" items={feasibility.suggestions} />
              <div className="flex flex-wrap gap-2 pt-2">
                <button type="button" className="btn-primary" disabled={!canDecide || deciding} onClick={() => onDecide('ACCEPT')}>
                  {deciding === 'ACCEPT' ? 'Saving…' : 'Accept'}
                </button>
                <button type="button" className="btn-secondary" disabled={!canDecide || deciding} onClick={() => onDecide('NEGOTIATE')}>
                  Negotiate
                </button>
                <button type="button" className="btn-danger" disabled={!canDecide || deciding} onClick={() => setConfirmReject(true)}>
                  Reject
                </button>
              </div>
              {result ? (
                <Link to={`/projects/${result.projectId}`} className="block text-sm text-brand-teal hover:underline">
                  Open project
                </Link>
              ) : null}
            </section>
          ) : null}
        </aside>
      </form>
      <ConfirmModal
        open={confirmReject}
        title="Reject this project?"
        description="The project will be marked as rejected and will not count toward your active workload."
        confirmLabel="Reject"
        danger
        onCancel={() => setConfirmReject(false)}
        onConfirm={() => {
          setConfirmReject(false)
          onDecide('REJECT')
        }}
      />
    </div>
  )
}

function Meta({ label, value }) {
  return (
    <div className="flex items-center justify-between text-sm">
      <span className="text-brand-ink/65">{label}</span>
      <span className="font-medium text-brand-ink">{value || '—'}</span>
    </div>
  )
}

function List({ title, items }) {
  if (!items?.length) return null
  return (
    <div>
      <h3 className="text-xs font-semibold uppercase tracking-wide text-brand-ink/65">{title}</h3>
      <ul className="mt-1 space-y-1 text-sm text-brand-ink/80">
        {items.map((item) => (
          <li key={item}>• {item}</li>
        ))}
      </ul>
    </div>
  )
}
