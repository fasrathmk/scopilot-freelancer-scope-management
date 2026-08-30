import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { cancelProject, completeProject, decideProject, deleteProject, getProject } from '../api/projects'
import PageHeader, { SectionTitle } from '../components/PageHeader'
import LoadingState from '../components/LoadingState'
import EmptyState from '../components/EmptyState'
import WorkloadBar from '../components/WorkloadBar'
import ScopeDnaView from '../components/ScopeDnaView'
import ConfirmModal from '../components/ConfirmModal'
import { ClassificationBadge, PriorityBadge, RecommendationBadge, StatusBadge } from '../components/StatusBadge'
import { useToast } from '../components/Toast'
import { formatDate, formatDateTime, formatMoney, formatRemaining, serviceLabel } from '../lib/format'
import { canAnalyzeRequest, canCancel, canComplete, canDecide, canViewScope, revisionUsage } from '../lib/projectActions'

const cancelReasons = ['Client cancelled', 'Budget issue', 'Requirements changed', 'Communication issue', 'Other']

export default function ProjectDetails() {
  const { id } = useParams()
  const navigate = useNavigate()
  const toast = useToast()
  const [project, setProject] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [actualHours, setActualHours] = useState('')
  const [busy, setBusy] = useState('')
  const [modal, setModal] = useState(null)
  const [cancelReason, setCancelReason] = useState('Client cancelled')

  function load() {
    setLoading(true)
    getProject(id)
      .then((data) => {
        setProject(data)
        setActualHours(data.actualHours ?? data.estimatedHours ?? '')
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }

  useEffect(() => {
    load()
  }, [id])

  async function onDecide(decision) {
    setBusy(decision)
    try {
      const updated = await decideProject(id, decision)
      setProject(updated)
      toast.show(
        decision === 'ACCEPT'
          ? 'Project accepted successfully.'
          : decision === 'NEGOTIATE'
            ? 'Project moved to negotiation.'
            : 'Project rejected.',
        'success',
      )
    } catch (err) {
      toast.show(err.message, 'error')
    } finally {
      setBusy('')
      setModal(null)
    }
  }

  async function onComplete() {
    setBusy('COMPLETE')
    try {
      const updated = await completeProject(id, Number(actualHours))
      setProject(updated)
      toast.show('Project completed.', 'success')
    } catch (err) {
      toast.show(err.message, 'error')
    } finally {
      setBusy('')
      setModal(null)
    }
  }

  async function onCancel() {
    setBusy('CANCEL')
    try {
      const updated = await cancelProject(id, cancelReason)
      setProject(updated)
      toast.show('Order cancelled.', 'success')
    } catch (err) {
      toast.show(err.message, 'error')
    } finally {
      setBusy('')
      setModal(null)
    }
  }

  async function onDelete() {
    setBusy('DELETE')
    try {
      await deleteProject(id)
      toast.show('Project deleted.', 'success')
      navigate('/projects')
    } catch (err) {
      toast.show(err.message, 'error')
      setBusy('')
      setModal(null)
    }
  }

  if (loading) return <LoadingState label="Loading project…" />
  if (error || !project) return <EmptyState title="Project not found" description={error} />

  const hourDiff =
    project.actualHours != null && project.estimatedHours != null
      ? Number(project.actualHours) - Number(project.estimatedHours)
      : null
  const status = project.projectStatus

  return (
    <div>
      <PageHeader
        title={project.title}
        description={`${project.clientName} · ${serviceLabel(project.serviceType)}`}
        actions={
          <>
            <StatusBadge status={status} deadline={project.deadline} />
            <PriorityBadge deadline={project.deadline} />
            {canAnalyzeRequest(status) ? (
              <Link to={`/projects/${project.id}/requests`} className="btn-primary">
                Analyze request
              </Link>
            ) : null}
            {canViewScope(status) ? (
              <Link to={`/projects/${project.id}/scope`} className="btn-secondary">
                ScopeDNA
              </Link>
            ) : null}
          </>
        }
      />

      <StatusTimeline status={status} />

      {canDecide(status) ? (
        <div className="mb-6 flex flex-wrap gap-2">
          <button type="button" className="btn-primary" disabled={busy} onClick={() => onDecide('ACCEPT')}>
            {busy === 'ACCEPT' ? 'Saving…' : 'Accept'}
          </button>
          <button type="button" className="btn-secondary" disabled={busy} onClick={() => onDecide('NEGOTIATE')}>
            Negotiate
          </button>
          <button type="button" className="btn-danger" disabled={busy} onClick={() => setModal('reject')}>
            Reject
          </button>
        </div>
      ) : null}

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <Info label="Budget" value={formatMoney(project.budget)} />
        <Info label="Deadline" value={formatDate(project.deadline)} hint={formatRemaining(project.deadline)} />
        <Info label="Estimated hours" value={project.estimatedHours ? `${project.estimatedHours}h` : '—'} />
        <Info label="Revisions" value={revisionUsage(project.revisionsUsed, project.revisionLimit, project.unlimitedRevisions)} />
      </div>

      <div className="mt-4 grid gap-4 sm:grid-cols-3">
        <Info label="Created" value={formatDate(project.createdAt)} />
        <Info label="Accepted" value={formatDate(project.acceptedAt)} />
        <Info
          label={status === 'CANCELLED' ? 'Cancelled' : 'Completed'}
          value={formatDate(project.cancelledAt || project.completedAt)}
        />
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-[minmax(0,1.2fr)_minmax(0,0.8fr)]">
        <div className="space-y-6">
          <section className="card">
            <SectionTitle>Project information</SectionTitle>
            <p className="mt-3 whitespace-pre-wrap text-sm text-brand-ink/80">{project.originalBrief}</p>
            {project.expectedDeliverables ? (
              <p className="mt-3 text-sm text-brand-ink/70">Deliverables: {project.expectedDeliverables}</p>
            ) : null}
            {project.notes ? <p className="mt-2 text-sm text-brand-ink/70">Notes: {project.notes}</p> : null}
            {project.cancellationReason ? (
              <p className="mt-2 text-sm text-brand-ink/70">Cancellation reason: {project.cancellationReason}</p>
            ) : null}
          </section>

          <section className="card">
            <div className="mb-4 flex items-center justify-between">
              <SectionTitle>Current ScopeDNA</SectionTitle>
              {canViewScope(status) ? (
                <Link to={`/projects/${project.id}/scope`} className="text-sm text-brand-teal hover:underline">
                  View history
                </Link>
              ) : null}
            </div>
            <ScopeDnaView scope={project.currentScope} compact />
          </section>

          <section className="card">
            <SectionTitle>Client request history</SectionTitle>
            {project.requestHistory?.length ? (
              <ul className="mt-4 space-y-3">
                {project.requestHistory.map((request) => (
                  <li key={request.id} className="rounded-md border border-brand-ink/10 p-3">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <ClassificationBadge value={request.finalClassification} />
                      <span className="text-xs text-brand-ink/65">{formatDateTime(request.createdAt)}</span>
                    </div>
                    <p className="mt-2 text-sm text-brand-ink">“{request.message}”</p>
                    <p className="mt-1 text-xs text-brand-ink/65">{request.explanation}</p>
                    {request.revisionNumber ? (
                      <p className="mt-1 text-xs text-brand-ink/70">Revision {request.revisionNumber}</p>
                    ) : null}
                  </li>
                ))}
              </ul>
            ) : (
              <p className="mt-3 text-sm text-brand-ink/65">No client requests analyzed yet.</p>
            )}
          </section>
        </div>

        <aside className="space-y-6">
          <section className="card space-y-3">
            <SectionTitle>Workload impact</SectionTitle>
            <WorkloadBar value={project.currentWorkloadImpact} label="Share of weekly capacity" />
            {project.feasibilityRecommendation ? (
              <div className="flex items-center justify-between text-sm">
                <span className="text-brand-ink/65">Original recommendation</span>
                <RecommendationBadge value={project.feasibilityRecommendation} />
              </div>
            ) : null}
          </section>

          {canComplete(status) ? (
            <section className="card">
              <SectionTitle>Complete project</SectionTitle>
              <p className="mt-2 text-sm text-brand-ink/70">Record actual hours so future estimates can adjust from history.</p>
              <div className="mt-4 space-y-3">
                <div>
                  <label className="label">Actual hours spent</label>
                  <input
                    className="input"
                    type="number"
                    min="0"
                    step="0.5"
                    value={actualHours}
                    onChange={(e) => setActualHours(e.target.value)}
                    required
                  />
                </div>
                <button type="button" className="btn-primary" disabled={busy} onClick={() => setModal('complete')}>
                  Complete Project
                </button>
              </div>
            </section>
          ) : null}

          {status === 'COMPLETED' ? (
            <section className="card space-y-2 text-sm">
              <SectionTitle>Completion record</SectionTitle>
              <p>Estimated hours: {project.estimatedHours ?? '—'}</p>
              <p>Actual hours: {project.actualHours ?? '—'}</p>
              <p>Difference: {hourDiff == null ? '—' : `${hourDiff > 0 ? '+' : ''}${hourDiff.toFixed(1)}`}</p>
            </section>
          ) : null}

          <section className="card space-y-3">
            <SectionTitle>More</SectionTitle>
            {canCancel(status) ? (
              <div>
                <button type="button" className="text-sm text-red-700 hover:underline" disabled={busy} onClick={() => setModal('cancel')}>
                  Cancel Order
                </button>
              </div>
            ) : null}
            <button type="button" className="btn-danger" disabled={busy} onClick={() => setModal('delete')}>
              Delete Project
            </button>
          </section>
        </aside>
      </div>

      <ConfirmModal
        open={modal === 'reject'}
        title="Reject this project?"
        description="The project will be marked as rejected and will not count toward your active workload."
        confirmLabel="Reject"
        danger
        onCancel={() => setModal(null)}
        onConfirm={() => onDecide('REJECT')}
      />
      <ConfirmModal
        open={modal === 'complete'}
        title="Complete this project?"
        description="Actual hours will be stored and remaining workload will be removed from the Digital Twin."
        confirmLabel="Complete Project"
        onCancel={() => setModal(null)}
        onConfirm={onComplete}
      />
      <ConfirmModal
        open={modal === 'cancel'}
        title="Cancel this order?"
        description="Use this when the client has cancelled an active order. The project will be removed from your active workload but its history and ScopeDNA will remain available."
        confirmLabel="Cancel Order"
        cancelLabel="Keep Project"
        danger
        onCancel={() => setModal(null)}
        onConfirm={onCancel}
      >
        <label className="label">Reason for cancellation</label>
        <select className="input" value={cancelReason} onChange={(e) => setCancelReason(e.target.value)}>
          {cancelReasons.map((reason) => (
            <option key={reason}>{reason}</option>
          ))}
        </select>
      </ConfirmModal>
      <ConfirmModal
        open={modal === 'delete'}
        title="Delete this project permanently?"
        description="This removes the project and its associated records. This action cannot be undone."
        confirmLabel="Delete Project"
        danger
        onCancel={() => setModal(null)}
        onConfirm={onDelete}
      />
    </div>
  )
}

function StatusTimeline({ status }) {
  const steps =
    status === 'CANCELLED'
      ? ['ACTIVE', 'CANCELLED']
      : status === 'REJECTED'
        ? ['ANALYZED', 'REJECTED']
        : ['ANALYZED', 'NEGOTIATION', 'ACTIVE', 'COMPLETED']
  return (
    <p className="mb-6 text-sm text-brand-ink/65">
      {steps.map((step, index) => (
        <span key={step}>
          <span className={step === status ? 'font-medium text-brand-ink' : ''}>{step.charAt(0) + step.slice(1).toLowerCase()}</span>
          {index < steps.length - 1 ? ' → ' : ''}
        </span>
      ))}
    </p>
  )
}

function Info({ label, value, hint }) {
  return (
    <div className="card">
      <div className="muted">{label}</div>
      <div className="mt-2 text-lg font-semibold text-brand-ink">{value}</div>
      {hint ? <p className="mt-1 text-xs text-brand-ink/65">{hint}</p> : null}
    </div>
  )
}
