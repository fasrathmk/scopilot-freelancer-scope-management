import { Link } from 'react-router-dom'
import Logo from '../components/Logo'

export default function AuthLayout({ title, children, footer }) {
  return (
    <div className="flex min-h-screen items-center justify-center bg-brand-canvas px-4 py-10">
      <div className="w-full max-w-md">
        <div className="mb-8 text-center">
          <Link to="/login" className="inline-flex w-full justify-center">
            <Logo className="mx-auto h-14 w-auto max-w-[260px]" />
          </Link>
          <p className="mt-3 text-sm text-brand-ink/65">Intelligent Scope & Workload Decision Support for Freelancers</p>
        </div>
        <div className="card p-6">
          <h1 className="mb-5 text-lg font-semibold tracking-tight text-brand-ink">{title}</h1>
          {children}
        </div>
        {footer ? <p className="mt-5 text-center text-sm text-brand-ink/70">{footer}</p> : null}
      </div>
    </div>
  )
}
