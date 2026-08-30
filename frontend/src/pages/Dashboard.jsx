import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getDashboard } from '../api/freelancer'
import PageHeader, { SectionTitle } from '../components/PageHeader'
import LoadingState from '../components/LoadingState'
import EmptyState from '../components/EmptyState'
import WorkloadBar from '../components/WorkloadBar'
import { DeadlineCell, PriorityBadge, StatusBadge } from '../components/StatusBadge'

function attentionAccent(reason = '') {
  const text = reason.toLowerCase()
  if (text.includes('overdue') || text.includes('passed') || text.includes('due today') || text.includes('due in 1')) {
    return 'border-l-brand-gold'
  }
  return 'border-l-brand-teal'
}

export default function Dashboard() {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    getDashboard()
      .then(setData)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [])

  if (loading) return <LoadingState label="Loading dashboard…" />
  if (error) {
    return (
      <EmptyState
        title="Unable to load dashboard"
        description={`${error} Start the Spring Boot API on port 8080 and confirm PostgreSQL is running.`}
      />
    )
  }

  return (
    <div>
      <PageHeader
        title="Dashboard"
        description={`Welcome back, ${data.freelancerName}. Review capacity before accepting new work.`}
        actions={
          <Link to="/projects/new" className="btn-primary">
            New project
          </Link>
        }
      />

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5">
        <div className="card">
          <div className="muted">Active projects</div>
          <div className="mt-2 text-2xl font-semibold tabular-nums text-brand-ink">{data.activeProjectCount}</div>
        </div>
        <div className="card">
          <div className="muted">Negotiations</div>
          <div className="mt-2 text-2xl font-semibold tabular-nums text-brand-ink">{data.negotiationCount ?? 0}</div>
        </div>
        <div className="card">
          <div className="muted">Current workload</div>
          <div className="mt-3">
            <WorkloadBar value={data.currentWorkload} label="This week" />
          </div>
        </div>
        <div className="card">
          <div className="muted">Available hours / week</div>
          <div className="mt-2 text-2xl font-semibold tabular-nums text-brand-ink">{data.availableHoursPerWeek}</div>
        </div>
        <div className="card">
          <div className="muted">Free capacity</div>
          <div className="mt-2 text-2xl font-semibold tabular-nums text-brand-ink">{data.freeHours}h</div>
          <p className="mt-1 text-xs text-brand-ink/65">{data.committedHours}h already committed</p>
        </div>
      </div>

      <div className="mt-7 grid gap-5 lg:grid-cols-2">
        <section className="card">
          <SectionTitle>Upcoming deadlines</SectionTitle>
          {data.upcomingDeadlines?.length ? (
            <ul className="mt-4 divide-y divide-brand-ink/10">
              {data.upcomingDeadlines.map((item) => (
                <li key={item.projectId} className="flex items-start justify-between gap-4 py-3.5 first:pt-1 last:pb-0">
                  <div className="min-w-0">
                    <Link to={`/projects/${item.projectId}`} className="text-sm font-medium text-brand-ink hover:text-brand-teal hover:underline">
                      {item.title}
                    </Link>
                    <p className="mt-0.5 text-xs text-brand-ink/65">{item.clientName}</p>
                    <div className="mt-2 flex flex-wrap gap-1.5">
                      <StatusBadge status={item.status} deadline={item.deadline} />
                      <PriorityBadge deadline={item.deadline} />
                    </div>
                  </div>
                  <div className="shrink-0 text-right">
                    <DeadlineCell deadline={item.deadline} />
                  </div>
                </li>
              ))}
            </ul>
          ) : (
            <p className="mt-4 text-sm text-brand-ink/65">No active deadlines.</p>
          )}
        </section>

        <section className="card">
          <SectionTitle accent="gold">Needs attention</SectionTitle>
          {data.needingAttention?.length ? (
            <ul className="mt-4 space-y-2.5">
              {data.needingAttention.map((item) => (
                <li
                  key={`${item.projectId}-${item.reason}`}
                  className={`rounded-lg border border-brand-ink/10 border-l-[3px] bg-white px-3 py-2.5 ${attentionAccent(item.reason)}`}
                >
                  <Link to={`/projects/${item.projectId}`} className="text-sm font-medium text-brand-ink hover:text-brand-teal hover:underline">
                    {item.title}
                  </Link>
                  <p className="mt-0.5 text-xs text-brand-ink/70">{item.reason}</p>
                </li>
              ))}
            </ul>
          ) : (
            <p className="mt-4 text-sm text-brand-ink/65">Nothing needs attention right now.</p>
          )}
        </section>
      </div>

      <section className="mt-7">
        <SectionTitle>Active projects</SectionTitle>
        {data.activeProjects?.length ? (
          <div className="table-wrap mt-3">
            <table className="min-w-full text-left text-sm">
              <thead className="bg-brand-canvas text-xs uppercase tracking-wide text-brand-ink/70">
                <tr>
                  <th className="px-4 py-3 font-medium">Project</th>
                  <th className="px-4 py-3 font-medium">Client</th>
                  <th className="px-4 py-3 font-medium">Status</th>
                  <th className="px-4 py-3 font-medium">Priority</th>
                  <th className="px-4 py-3 font-medium">Deadline</th>
                  <th className="px-4 py-3 font-medium">Hours</th>
                  <th className="px-4 py-3 font-medium">Revisions</th>
                </tr>
              </thead>
              <tbody>
                {data.activeProjects.map((project) => (
                  <tr key={project.id} className="border-t border-brand-ink/10 transition-colors hover:bg-brand-canvas/70">
                    <td className="px-4 py-3.5">
                      <Link to={`/projects/${project.id}`} className="font-medium text-brand-ink hover:text-brand-teal hover:underline">
                        {project.title}
                      </Link>
                    </td>
                    <td className="px-4 py-3.5 text-brand-ink/70">{project.clientName}</td>
                    <td className="px-4 py-3.5">
                      <StatusBadge status={project.projectStatus} deadline={project.deadline} />
                    </td>
                    <td className="px-4 py-3.5">
                      <PriorityBadge deadline={project.deadline} />
                    </td>
                    <td className="px-4 py-3.5">
                      <DeadlineCell deadline={project.deadline} />
                    </td>
                    <td className="px-4 py-3.5 tabular-nums text-brand-ink/70">{project.estimatedHours ?? '—'}h</td>
                    <td className="px-4 py-3.5 tabular-nums text-brand-ink/70">
                      {project.unlimitedRevisions ? `${project.revisionsUsed} / Unlimited` : `${project.revisionsUsed}/${project.revisionLimit}`}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="mt-3">
            <EmptyState
              title="No projects yet."
              description="Create a project from a client brief to get started."
              action={
                <Link to="/projects/new" className="btn-primary">
                  Create your first project
                </Link>
              }
            />
          </div>
        )}
      </section>
    </div>
  )
}
