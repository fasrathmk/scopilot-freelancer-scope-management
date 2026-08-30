import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useState } from 'react'
import { useAuth } from '../auth/AuthContext'
import Logo from './Logo'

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
    <div className="min-h-screen bg-brand-canvas lg:flex">
      <aside className="border-b border-brand-ink/10 bg-white lg:flex lg:w-64 lg:shrink-0 lg:flex-col lg:border-b-0 lg:border-r">
        <div className="flex items-center justify-between gap-3 px-5 py-5">
          <NavLink to="/" className="min-w-0" onClick={() => setOpen(false)}>
            <Logo className="h-8 w-auto max-w-[168px]" />
          </NavLink>
          <button type="button" className="btn-secondary px-2.5 py-1 text-xs lg:hidden" onClick={() => setOpen((value) => !value)}>
            Menu
          </button>
        </div>
        <nav className={`${open ? 'block' : 'hidden'} border-t border-brand-ink/10 px-3 py-3 lg:block lg:border-t-0 lg:flex-1`}>
          {links.map((link) => (
            <NavLink
              key={link.to}
              to={link.to}
              end={link.to === '/'}
              onClick={() => setOpen(false)}
              className={({ isActive }) =>
                `mb-0.5 block rounded-lg border-l-2 px-3 py-2 text-sm transition-colors ${
                  isActive
                    ? 'border-brand-teal bg-brand-teal/10 font-medium text-brand-ink'
                    : 'border-transparent text-brand-ink/70 hover:bg-brand-canvas hover:text-brand-ink'
                }`
              }
            >
              {link.label}
            </NavLink>
          ))}
          <div className="mt-4 border-t border-brand-ink/10 px-2 pt-3 lg:hidden">
            <p className="truncate text-xs text-brand-ink/65">{username}</p>
            <button type="button" className="mt-2 text-sm text-brand-ink/80 hover:text-brand-ink" onClick={signOut}>
              Sign Out
            </button>
          </div>
        </nav>
        <div className="hidden border-t border-brand-ink/10 px-5 py-4 lg:block">
          <p className="truncate text-xs text-brand-ink/65">{username}</p>
          <button type="button" className="mt-2 text-sm text-brand-ink/80 hover:text-brand-ink hover:underline" onClick={signOut}>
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
