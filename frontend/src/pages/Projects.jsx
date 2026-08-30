import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { listProjects } from '../api/projects'
import PageHeader from '../components/PageHeader'
import LoadingState from '../components/LoadingState'
import EmptyState from '../components/EmptyState'
import { DeadlineCell, PriorityBadge, StatusBadge } from '../components/StatusBadge'
import { formatMoney, serviceLabel } from '../lib/format'

export default function Projects() {
  const [projects, setProjects] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    listProjects()
      .then(setProjects)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [])

  if (loading) return <LoadingState label="Loading projects…" />
  if (error) return <EmptyState title="Unable to load projects" description={error} />

  return (
    <div>
      <PageHeader
        title="Projects"
        description="Every brief, decision, and scope version lives here."
        actions={
          <Link to="/projects/new" className="btn-primary">
            New project
          </Link>
        }
      />
      {projects.length === 0 ? (
        <EmptyState
          title="No projects yet."
          action={
            <Link to="/projects/new" className="btn-primary">
              Create your first project
            </Link>
          }
        />
      ) : (
        <div className="table-wrap">
          <table className="min-w-full text-left text-sm">
            <thead className="bg-brand-canvas text-xs uppercase tracking-wide text-brand-ink/70">
              <tr>
                <th className="px-4 py-3 font-medium">Project</th>
                <th className="px-4 py-3 font-medium">Client</th>
                <th className="px-4 py-3 font-medium">Service</th>
                <th className="px-4 py-3 font-medium">Status</th>
                <th className="px-4 py-3 font-medium">Priority</th>
                <th className="px-4 py-3 font-medium">Budget</th>
                <th className="px-4 py-3 font-medium">Deadline</th>
                <th className="px-4 py-3 font-medium">Actions</th>
              </tr>
            </thead>
            <tbody>
              {projects.map((project) => (
                <tr key={project.id} className="border-t border-brand-ink/10 transition-colors hover:bg-brand-canvas/70">
                  <td className="px-4 py-3.5">
                    <Link to={`/projects/${project.id}`} className="font-medium text-brand-ink hover:text-brand-teal hover:underline">
                      {project.title}
                    </Link>
                  </td>
                  <td className="px-4 py-3.5 text-brand-ink/70">{project.clientName}</td>
                  <td className="px-4 py-3.5 text-brand-ink/70">{serviceLabel(project.serviceType)}</td>
                  <td className="px-4 py-3.5">
                    <StatusBadge status={project.projectStatus} deadline={project.deadline} />
                  </td>
                  <td className="px-4 py-3.5">
                    <PriorityBadge deadline={project.deadline} />
                  </td>
                  <td className="px-4 py-3.5 text-brand-ink/70">{formatMoney(project.budget)}</td>
                  <td className="px-4 py-3.5">
                    <DeadlineCell deadline={project.deadline} />
                  </td>
                  <td className="px-4 py-3.5">
                    <Link to={`/projects/${project.id}`} className="text-sm font-medium text-accent-dark hover:text-brand-teal hover:underline">
                      View
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
