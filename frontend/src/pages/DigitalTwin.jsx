import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { getDigitalTwin } from '../api/freelancer'
import PageHeader, { SectionTitle } from '../components/PageHeader'
import LoadingState from '../components/LoadingState'
import EmptyState from '../components/EmptyState'
import WorkloadBar from '../components/WorkloadBar'
import { DeadlineCell, PriorityBadge, StatusBadge } from '../components/StatusBadge'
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
          <SectionTitle>Weekly capacity</SectionTitle>
          <div className="mt-4 h-56">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData}>
                <CartesianGrid stroke="#e6e6e2" vertical={false} />
                <XAxis dataKey="name" tick={{ fontSize: 12, fill: '#132228' }} />
                <YAxis tick={{ fontSize: 12, fill: '#132228' }} />
                <Tooltip />
                <Bar dataKey="hours" fill="#589C80" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </section>

        <section className="card">
          <SectionTitle>Skills</SectionTitle>
          {data.skills?.length ? (
            <ul className="mt-4 space-y-3">
              {data.skills.map((skill) => (
                <li key={skill.skillName} className="flex items-center justify-between text-sm">
                  <span>{skill.skillName}</span>
                  <span className="rounded-md bg-brand-teal/10 px-2 py-0.5 text-xs font-medium text-brand-ink">{skill.level}</span>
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
          <p className="mt-4 text-sm text-brand-ink/70">{data.historyNote}</p>
          <p className="mt-1 text-xs text-brand-ink/65">Historical adjustment factor: ×{data.historicalAdjustmentFactor}</p>
        </section>
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <section className="card">
          <SectionTitle>Active projects</SectionTitle>
          {data.activeProjects?.length ? (
            <ul className="mt-4 divide-y divide-brand-ink/10">
              {data.activeProjects.map((project) => (
                <li key={project.id} className="flex items-start justify-between gap-3 py-3">
                  <div className="min-w-0">
                    <Link to={`/projects/${project.id}`} className="text-sm font-medium text-brand-ink hover:text-brand-teal hover:underline">
                      {project.title}
                    </Link>
                    <p className="text-xs text-brand-ink/65">
                      {project.clientName} · {project.estimatedHours}h · due {formatDate(project.deadline)}
                    </p>
                    <div className="mt-2 flex flex-wrap gap-1">
                      <StatusBadge status={project.status} deadline={project.deadline} />
                      <PriorityBadge deadline={project.deadline} />
                    </div>
                  </div>
                  <DeadlineCell deadline={project.deadline} />
                </li>
              ))}
            </ul>
          ) : (
            <p className="mt-3 text-sm text-brand-ink/65">No active projects.</p>
          )}
        </section>

        <section className="card">
          <SectionTitle>Completed history</SectionTitle>
          {data.completedHistory?.length ? (
            <ul className="mt-4 divide-y divide-brand-ink/10">
              {data.completedHistory.map((project) => (
                <li key={project.id} className="py-3 text-sm">
                  <div className="font-medium text-brand-ink">{project.title}</div>
                  <p className="text-xs text-brand-ink/65">
                    {serviceLabel(project.serviceType)} · estimated {project.estimatedHours}h · actual {project.actualHours}h ·
                    diff {project.difference > 0 ? '+' : ''}
                    {project.difference}
                  </p>
                </li>
              ))}
            </ul>
          ) : (
            <p className="mt-3 text-sm text-brand-ink/65">Complete a project to start building estimate history.</p>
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
