import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getDashboard } from '../api/freelancer'
import PageHeader from '../components/PageHeader'
import LoadingState from '../components/LoadingState'
import EmptyState from '../components/EmptyState'
import WorkloadBar from '../components/WorkloadBar'
import { StatusBadge } from '../components/StatusBadge'
import { formatDate } from '../lib/format'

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

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <div className="card">
          <div className="muted">Active projects</div>
          <div className="mt-2 text-2xl font-semibold">{data.activeProjectCount}</div>
        </div>
        <div className="card">
          <div className="muted">Negotiations</div>
          <div className="mt-2 text-2xl font-semibold">{data.negotiationCount ?? 0}</div>
        </div>
        <div className="card">
          <div className="muted">Current workload</div>
          <div className="mt-3">
            <WorkloadBar value={data.currentWorkload} label="This week" />
          </div>
        </div>
        <div className="card">
          <div className="muted">Available hours / week</div>
          <div className="mt-2 text-2xl font-semibold">{data.availableHoursPerWeek}</div>
        </div>
        <div className="card">
          <div className="muted">Free capacity</div>
          <div className="mt-2 text-2xl font-semibold">{data.freeHours}h</div>
          <p className="mt-1 text-xs text-slate-500">{data.committedHours}h already committed</p>
        </div>
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <section className="card">
          <h2 className="text-sm font-semibold text-slate-900">Upcoming deadlines</h2>
          {data.upcomingDeadlines?.length ? (
            <ul className="mt-4 divide-y divide-slate-100">
              {data.upcomingDeadlines.map((item) => (
                <li key={item.projectId} className="flex items-center justify-between py-3">
                  <div>
                    <Link to={`/projects/${item.projectId}`} className="text-sm font-medium text-slate-900 hover:underline">
                      {item.title}
                    </Link>
                    <p className="text-xs text-slate-500">{item.clientName}</p>
                  </div>
                  <div className="text-right">
                    <div className="text-sm text-slate-700">{formatDate(item.deadline)}</div>
                    <StatusBadge status={item.status} />
                  </div>
                </li>
              ))}
            </ul>
          ) : (
            <p className="mt-4 text-sm text-slate-500">No active deadlines.</p>
          )}
        </section>

        <section className="card">
          <h2 className="text-sm font-semibold text-slate-900">Needs attention</h2>
          {data.needingAttention?.length ? (
            <ul className="mt-4 space-y-3">
              {data.needingAttention.map((item) => (
                <li key={`${item.projectId}-${item.reason}`} className="rounded-md border border-slate-200 px-3 py-2">
                  <Link to={`/projects/${item.projectId}`} className="text-sm font-medium text-slate-900 hover:underline">
                    {item.title}
                  </Link>
                  <p className="text-xs text-slate-500">{item.reason}</p>
                </li>
              ))}
            </ul>
          ) : (
            <p className="mt-4 text-sm text-slate-500">Nothing needs attention right now.</p>
          )}
        </section>
      </div>

      <section className="mt-6">
        <h2 className="mb-3 text-sm font-semibold text-slate-900">Active projects</h2>
        {data.activeProjects?.length ? (
          <div className="overflow-hidden rounded-lg border border-slate-200 bg-white">
            <table className="min-w-full text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-4 py-3 font-medium">Project</th>
                  <th className="px-4 py-3 font-medium">Client</th>
                  <th className="px-4 py-3 font-medium">Deadline</th>
                  <th className="px-4 py-3 font-medium">Hours</th>
                  <th className="px-4 py-3 font-medium">Revisions</th>
                </tr>
              </thead>
              <tbody>
                {data.activeProjects.map((project) => (
                  <tr key={project.id} className="border-t border-slate-100">
                    <td className="px-4 py-3">
                      <Link to={`/projects/${project.id}`} className="font-medium text-slate-900 hover:underline">
                        {project.title}
                      </Link>
                    </td>
                    <td className="px-4 py-3 text-slate-600">{project.clientName}</td>
                    <td className="px-4 py-3 text-slate-600">{formatDate(project.deadline)}</td>
                    <td className="px-4 py-3 text-slate-600">{project.estimatedHours ?? '—'}h</td>
                    <td className="px-4 py-3 text-slate-600">
                      {project.unlimitedRevisions ? `${project.revisionsUsed} / Unlimited` : `${project.revisionsUsed}/${project.revisionLimit}`}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyState
            title="No projects yet."
            description="Create a project from a client brief to get started."
            action={
              <Link to="/projects/new" className="btn-primary">
                Create your first project
              </Link>
            }
          />
        )}
      </section>
    </div>
  )
}
