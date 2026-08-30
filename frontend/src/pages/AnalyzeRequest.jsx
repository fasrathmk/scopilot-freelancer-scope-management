import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { acceptScopeChange, analyzeRequest, getProject } from '../api/projects'
import PageHeader, { SectionTitle } from '../components/PageHeader'
import LoadingState from '../components/LoadingState'
import EmptyState from '../components/EmptyState'
import WorkloadBar from '../components/WorkloadBar'
import { ClassificationBadge, PriorityBadge, RecommendationBadge, StatusBadge } from '../components/StatusBadge'
import { useToast } from '../components/Toast'
import { revisionUsage } from '../lib/projectActions'

const demos = [
  'Please make the icon slightly bigger.',
  'Please try another font and make the gold slightly darker.',
  'Can you also design a business card using this logo?',
  'Make it better.',
]

export default function AnalyzeRequest() {
  const { id } = useParams()
  const toast = useToast()
  const [project, setProject] = useState(null)
  const [message, setMessage] = useState('')
  const [result, setResult] = useState(null)
  const [loading, setLoading] = useState(true)
  const [analyzing, setAnalyzing] = useState(false)
  const [accepting, setAccepting] = useState(false)
  const [copied, setCopied] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    getProject(id)
      .then(setProject)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [id])

  async function onAnalyze(event) {
    event.preventDefault()
    if (!message.trim()) return
    setAnalyzing(true)
    setCopied(false)
    try {
      const analysis = await analyzeRequest(id, message.trim())
      setResult(analysis)
      const refreshed = await getProject(id)
      setProject(refreshed)
      toast.show('Request classified against ScopeDNA.', 'success')
    } catch (err) {
      toast.show(err.message, 'error')
    } finally {
      setAnalyzing(false)
    }
  }

  async function copyReply() {
    if (!result?.suggestedReply) return
    await navigator.clipboard.writeText(result.suggestedReply)
    setCopied(true)
    toast.show('Suggested reply copied. Review it before sending.', 'success')
  }

  async function onAcceptScope() {
    if (!result?.request?.id) return
    setAccepting(true)
    try {
      await acceptScopeChange(id, { clientRequestId: result.request.id })
      const refreshed = await getProject(id)
      setProject(refreshed)
      toast.show('Additional scope accepted. ScopeDNA version created.', 'success')
    } catch (err) {
      toast.show(err.message, 'error')
    } finally {
      setAccepting(false)
    }
  }

  if (loading) return <LoadingState label="Loading project…" />
  if (error || !project) return <EmptyState title="Unable to analyze requests" description={error} />

  const request = result?.request
  const extra = result?.additionalScope

  return (
    <div>
      <PageHeader
        title="Analyze client request"
        description={`Compare a new message against ${project.title}'s ScopeDNA. Classification is reviewed by backend rules, including revision limits.`}
        actions={
          <>
            <StatusBadge status={project.projectStatus} deadline={project.deadline} />
            <PriorityBadge deadline={project.deadline} />
            <Link to={`/projects/${id}`} className="btn-secondary">
              Back to project
            </Link>
          </>
        }
      />

      <div className="grid gap-6 lg:grid-cols-[minmax(0,0.95fr)_minmax(0,1.05fr)]">
        <form onSubmit={onAnalyze} className="card space-y-4">
          <div>
            <label className="label">Project</label>
            <input className="input bg-brand-canvas" value={`${project.title} — ${project.clientName}`} readOnly />
          </div>
          <div>
            <label className="label">Client request / message</label>
            <textarea
              className="input min-h-40"
              value={message}
              onChange={(e) => setMessage(e.target.value)}
              placeholder="Paste the client's message"
              required
            />
          </div>
          <div className="flex flex-wrap gap-2">
            {demos.map((demo) => (
              <button key={demo} type="button" className="btn-secondary text-xs" onClick={() => setMessage(demo)}>
                {demo}
              </button>
            ))}
          </div>
          <div className="text-sm text-brand-ink/70">
            Revisions used: {revisionUsage(project.revisionsUsed, project.revisionLimit, project.unlimitedRevisions)}
          </div>
          <button type="submit" className="btn-primary" disabled={analyzing || project.projectStatus !== 'ACTIVE'}>
            {analyzing ? 'Analyzing request…' : 'Analyze Request'}
          </button>
          {project.projectStatus !== 'ACTIVE' ? (
            <p className="text-xs text-brand-ink/65">Requests can only be analyzed while the project is active.</p>
          ) : null}
        </form>

        <section className="card space-y-4">
          {!request ? (
            <p className="text-sm text-brand-ink/65">
              Paste a message to classify it as a normal revision, new scope, revision-limit exceeded, or clarification required.
            </p>
          ) : (
            <>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <SectionTitle>Classification</SectionTitle>
                <ClassificationBadge value={request.finalClassification} />
              </div>
              <p className="text-sm text-brand-ink/80">{request.explanation}</p>
              <div className="grid gap-2 text-sm sm:grid-cols-2">
                <Meta label="Classification" value={request.finalClassification} />
                <Meta label="Reason" value={request.explanation} />
                <Meta
                  label="Revision count"
                  value={
                    request.finalClassification === 'NORMAL_REVISION' || result.unlimitedRevisions
                      ? `Revision ${revisionUsage(project.revisionsUsed, result.revisionLimit, result.unlimitedRevisions)}`
                      : revisionUsage(project.revisionsUsed, result.revisionLimit, result.unlimitedRevisions)
                  }
                />
                <Meta label="Suggested action" value={request.suggestedAction} />
              </div>
              {request.detectedScopeItems?.length ? (
                <div>
                  <h3 className="text-xs font-semibold uppercase tracking-wide text-brand-ink/65">Scope change</h3>
                  <ul className="mt-1 text-sm text-brand-ink/80">
                    {request.detectedScopeItems.map((item) => (
                      <li key={item}>• {item}</li>
                    ))}
                  </ul>
                </div>
              ) : null}

              {extra ? (
                <div className="rounded-md border border-brand-ink/10 p-4">
                  <div className="mb-3 flex items-center justify-between">
                    <SectionTitle>Digital Twin re-simulation</SectionTitle>
                    <RecommendationBadge value={extra.recommendation} />
                  </div>
                  <p className="text-sm text-brand-ink/70">Additional estimated effort: {extra.additionalHours}h</p>
                  <p className="mb-3 text-sm text-brand-ink/70">Deadline risk: {extra.deadlineRisk}</p>
                  <WorkloadBar value={extra.currentWorkload} label="Current workload" />
                  <div className="mt-3">
                    <WorkloadBar value={extra.projectedWorkload} label="Projected workload" />
                  </div>
                  <ul className="mt-3 space-y-1 text-sm text-brand-ink/80">
                    {extra.suggestions?.map((item) => (
                      <li key={item}>• {item}</li>
                    ))}
                  </ul>
                  <button type="button" className="btn-primary mt-4" onClick={onAcceptScope} disabled={accepting}>
                    {accepting ? 'Updating ScopeDNA…' : 'Accept additional scope'}
                  </button>
                </div>
              ) : null}

              <div>
                <SectionTitle>Suggested client reply</SectionTitle>
                <p className="mt-2 rounded-lg bg-brand-canvas p-3 text-sm text-brand-ink">{result.suggestedReply}</p>
                <p className="mt-2 text-xs text-brand-ink/65">Review this message before sending. It is not sent automatically.</p>
                <button type="button" className="btn-secondary mt-3" onClick={copyReply}>
                  {copied ? 'Copied' : 'Copy Suggested Reply'}
                </button>
              </div>
            </>
          )}
        </section>
      </div>
    </div>
  )
}

function Meta({ label, value }) {
  return (
    <div>
      <div className="text-xs text-brand-ink/65">{label}</div>
      <div className="font-medium text-brand-ink">{value || '—'}</div>
    </div>
  )
}
