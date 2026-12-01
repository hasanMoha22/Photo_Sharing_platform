import React from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import Button from './Button'

export default function Navbar() {
  const { currentUser, logout } = useAuth()
  const navigate = useNavigate()

  return (
    <header className="flex h-16 items-center justify-between border-b border-slate-200 bg-white px-6">
      <div className="flex items-center gap-2">
        <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-brand-600 text-sm font-bold text-white">
          PS
        </div>
        <span className="font-semibold text-slate-800">Photo Sharing Platform</span>
      </div>

      <div className="flex items-center gap-4">
        <div className="text-right">
          <p className="text-sm font-medium text-slate-700">{currentUser?.name}</p>
          <p className="text-xs text-slate-400">{currentUser?.role}</p>
        </div>
        <Button
          variant="secondary"
          onClick={() => {
            logout()
            navigate('/login')
          }}
        >
          Logout
        </Button>
      </div>
    </header>
  )
}
