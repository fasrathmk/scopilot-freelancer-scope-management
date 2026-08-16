import { Link } from 'react-router-dom'

export default function AuthLayout({ title, children, footer }) {
  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4 py-10">
      <div className="w-full max-w-md">
        <div className="mb-6 text-center">
          <Link to="/login" className="text-xl font-semibold text-slate-900">
            Scopilot
          </Link>
          <p className="mt-2 text-sm text-slate-500">Intelligent Scope & Workload Decision Support for Freelancers</p>
        </div>
        <div className="card">
          <h1 className="mb-4 text-lg font-semibold text-slate-900">{title}</h1>
          {children}
        </div>
        {footer ? <p className="mt-4 text-center text-sm text-slate-600">{footer}</p> : null}
      </div>
    </div>
  )
}
