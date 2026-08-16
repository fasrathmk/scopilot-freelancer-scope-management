import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { getDigitalTwin } from '../api/freelancer'
import PageHeader from '../components/PageHeader'
import LoadingState from '../components/LoadingState'
import EmptyState from '../components/EmptyState'
import WorkloadBar from '../components/WorkloadBar'
import { formatDate, serviceLabel } from '../lib/format'

export default function DigitalTwin() {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    getDigitalTwin()
      .then(setData)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [])

  if (loading) return <LoadingState label="Loading Digital Twin…" />
  if (error) return <EmptyState title="Unable to load Digital Twin" description={error} />

  const chartData = [
    { name: 'Committed', hours: data.committedHours },
    { name: 'Free', hours: data.freeCapacity },
  ]

  return (
    <div>
      <PageHeader
        title="Freelancer Digital Twin"
        description="A live picture of capacity, skills, and delivery history. It recommends; it does not decide."
      />

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <Stat label="Hours / week" value={data.availableHoursPerWeek} />
        <Stat label="Committed hours" value={`${data.committedHours}h`} />
        <Stat label="Free capacity" value={`${data.freeCapacity}h`} />
        <div className="card">
          <WorkloadBar value={data.workloadPercent} />
        </div>
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <section className="card">
          <h2 className="text-sm font-semibold">Weekly capacity</h2>
          <div className="mt-4 h-56">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData}>
                <CartesianGrid stroke="#e5e7eb" vertical={false} />
                <XAxis dataKey="name" tick={{ fontSize: 12 }} />
                <YAxis tick={{ fontSize: 12 }} />
                <Tooltip />
                <Bar dataKey="hours" fill="#3f4c7a" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </section>

        <section className="card">
          <h2 className="text-sm font-semibold">Skills</h2>
          {data.skills?.length ? (
            <ul className="mt-4 space-y-3">
              {data.skills.map((skill) => (
                <li key={skill.skillName} className="flex items-center justify-between text-sm">
                  <span>{skill.skillName}</span>
                  <span className="rounded bg-slate-100 px-2 py-0.5 text-xs font-medium text-slate-700">{skill.level}</span>
                </li>
              ))}
            </ul>
          ) : (
            <EmptyState
              title="No skills added yet."
              action={
                <Link to="/settings" className="btn-primary">
                  Add Skill
                </Link>
              }
            />
          )}
          <p className="mt-4 text-sm text-slate-600">{data.historyNote}</p>
          <p className="mt-1 text-xs text-slate-500">Historical adjustment factor: ×{data.historicalAdjustmentFactor}</p>
        </section>
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <section className="card">
          <h2 className="text-sm font-semibold">Active projects</h2>
          {data.activeProjects?.length ? (
            <ul className="mt-4 divide-y divide-slate-100">
              {data.activeProjects.map((project) => (
                <li key={project.id} className="py-3">
                  <Link to={`/projects/${project.id}`} className="text-sm font-medium hover:underline">
                    {project.title}
                  </Link>
                  <p className="text-xs text-slate-500">
                    {project.clientName} · {project.estimatedHours}h · due {formatDate(project.deadline)}
                  </p>
                </li>
              ))}
            </ul>
          ) : (
            <p className="mt-3 text-sm text-slate-500">No active projects.</p>
          )}
        </section>

        <section className="card">
          <h2 className="text-sm font-semibold">Completed history</h2>
          {data.completedHistory?.length ? (
            <ul className="mt-4 divide-y divide-slate-100">
              {data.completedHistory.map((project) => (
                <li key={project.id} className="py-3 text-sm">
                  <div className="font-medium">{project.title}</div>
                  <p className="text-xs text-slate-500">
                    {serviceLabel(project.serviceType)} · estimated {project.estimatedHours}h · actual {project.actualHours}h ·
                    diff {project.difference > 0 ? '+' : ''}
                    {project.difference}
                  </p>
                </li>
              ))}
            </ul>
          ) : (
            <p className="mt-3 text-sm text-slate-500">Complete a project to start building estimate history.</p>
          )}
        </section>
      </div>
    </div>
  )
}

function Stat({ label, value }) {
  return (
    <div className="card">
      <div className="muted">{label}</div>
      <div className="mt-2 text-2xl font-semibold">{value}</div>
    </div>
  )
}
