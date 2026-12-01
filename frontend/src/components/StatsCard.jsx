import React from 'react'

export default function StatsCard({ label, value, icon }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-center justify-between">
        <div>
          <p className="text-sm font-medium text-slate-500">{label}</p>
          <p className="mt-1 text-2xl font-bold text-slate-800">{value}</p>
        </div>
        {icon && <div className="rounded-xl bg-brand-50 p-3 text-brand-600">{icon}</div>}
      </div>
    </div>
  )
}
