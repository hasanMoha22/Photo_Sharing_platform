import React from 'react'
import { NavLink } from 'react-router-dom'

const adminLinks = [
  { to: '/admin/dashboard', label: 'Dashboard' },
  { to: '/admin/events', label: 'Events' },
]

const teamLinks = [
  { to: '/team/dashboard', label: 'Dashboard' },
  { to: '/team/events', label: 'My Events' },
]

export default function Sidebar({ role }) {
  const links = role === 'ADMIN' ? adminLinks : teamLinks
  return (
    <aside className="hidden w-56 shrink-0 border-r border-slate-200 bg-white px-3 py-6 md:block">
      <nav className="space-y-1">
        {links.map((link) => (
          <NavLink
            key={link.to}
            to={link.to}
            className={({ isActive }) =>
              `block rounded-lg px-3 py-2 text-sm font-medium transition ${
                isActive ? 'bg-brand-50 text-brand-700' : 'text-slate-600 hover:bg-slate-100'
              }`
            }
          >
            {link.label}
          </NavLink>
        ))}
      </nav>
    </aside>
  )
}
