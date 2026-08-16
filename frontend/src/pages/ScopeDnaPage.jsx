import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getScope } from '../api/projects'
import PageHeader from '../components/PageHeader'
import LoadingState from '../components/LoadingState'
import EmptyState from '../components/EmptyState'
import ScopeDnaView from '../components/ScopeDnaView'

export default function ScopeDnaPage() {
  const { id } = useParams()
  const [scope, setScope] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    getScope(id)
      .then(setScope)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [id])

  if (loading) return <LoadingState label="Loading ScopeDNA…" />
  if (error) return <EmptyState title="Unable to load ScopeDNA" description={error} />

  return (
    <div>
      <PageHeader
        title="ScopeDNA"
        description="The structured, versioned record of what was agreed — not a chat log."
        actions={
          <Link to={`/projects/${id}`} className="btn-secondary">
            Back to project
          </Link>
        }
      />
      <section className="card">
        <ScopeDnaView scope={scope} />
      </section>
    </div>
  )
}
