import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useState } from 'react'
import { useAuth } from '../auth/AuthContext'

const links = [
  { to: '/', label: 'Dashboard' },
  { to: '/projects/new', label: 'New Project' },
  { to: '/projects', label: 'Projects' },
  { to: '/digital-twin', label: 'Digital Twin' },
  { to: '/settings', label: 'Settings' },
]

export default function Layout() {
  const [open, setOpen] = useState(false)
  const { username, logout } = useAuth()
  const navigate = useNavigate()

  function signOut() {
    logout()
    navigate('/login')
  }

  return (
    <div className="min-h-screen lg:flex">
      <aside className="border-b border-slate-200 bg-white lg:flex lg:w-60 lg:flex-col lg:border-b-0 lg:border-r">
        <div className="flex items-center justify-between px-5 py-4">
          <div>
            <div className="text-base font-semibold tracking-tight text-slate-900">Scopilot</div>
            <div className="mt-0.5 text-[11px] leading-4 text-slate-500">Intelligent Scope & Workload Decision Support</div>
          </div>
          <button type="button" className="btn-secondary px-2 py-1 lg:hidden" onClick={() => setOpen((value) => !value)}>
            Menu
          </button>
        </div>
        <nav className={`${open ? 'block' : 'hidden'} border-t border-slate-200 px-3 py-3 lg:block lg:border-t-0 lg:flex-1`}>
          {links.map((link) => (
            <NavLink
              key={link.to}
              to={link.to}
              end={link.to === '/'}
              onClick={() => setOpen(false)}
              className={({ isActive }) =>
                `mb-1 block rounded-md px-3 py-2 text-sm ${
                  isActive ? 'bg-slate-100 font-medium text-slate-900' : 'text-slate-600 hover:bg-slate-50 hover:text-slate-900'
                }`
              }
            >
              {link.label}
            </NavLink>
          ))}
          <div className="mt-4 border-t border-slate-200 px-1 pt-3 lg:hidden">
            <p className="truncate text-xs text-slate-500">{username}</p>
            <button type="button" className="mt-2 text-sm text-slate-700" onClick={signOut}>
              Sign Out
            </button>
          </div>
        </nav>
        <div className="hidden border-t border-slate-200 px-4 py-3 lg:block">
          <p className="truncate text-xs text-slate-500">{username}</p>
          <button type="button" className="mt-2 text-sm text-slate-700 hover:underline" onClick={signOut}>
            Sign Out
          </button>
        </div>
      </aside>
      <main className="flex-1 px-4 py-6 sm:px-6 lg:px-8">
        <div className="mx-auto max-w-6xl">
          <Outlet />
        </div>
      </main>
    </div>
  )
}
