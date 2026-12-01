import React, { useEffect, useState } from 'react'
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts'
import Layout from '../../components/Layout'
import StatsCard from '../../components/StatsCard'
import LoadingSpinner from '../../components/LoadingSpinner'
import ErrorMessage from '../../components/ErrorMessage'
import { dashboardApi } from '../../api/dashboardApi'
import { extractErrorMessage } from '../../api/client'

export default function AdminDashboard() {
  const [stats, setStats] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    dashboardApi
      .stats()
      .then(setStats)
      .catch((err) => setError(extractErrorMessage(err, 'Could not load dashboard stats')))
      .finally(() => setLoading(false))
  }, [])

  const chartData = stats
    ? [
        { name: 'Events', value: stats.totalEvents },
        { name: 'Team', value: stats.totalTeamMembers },
        { name: 'Photos', value: stats.totalPhotos },
        { name: 'Selected', value: stats.totalSelectedPhotos },
        { name: 'Published', value: stats.publishedGalleries },
      ]
    : []

  return (
    <Layout>
      <h1 className="mb-6 text-2xl font-bold text-slate-800">Dashboard</h1>

      {loading && <LoadingSpinner />}
      {error && <ErrorMessage message={error} />}

      {stats && (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
            <StatsCard label="Total Events" value={stats.totalEvents} />
            <StatsCard label="Team Members" value={stats.totalTeamMembers} />
            <StatsCard label="Uploaded Photos" value={stats.totalPhotos} />
            <StatsCard label="Selected Photos" value={stats.totalSelectedPhotos} />
            <StatsCard label="Published Galleries" value={stats.publishedGalleries} />
          </div>

          <div className="mt-8 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <h2 className="mb-4 text-sm font-semibold text-slate-700">Overview</h2>
            <ResponsiveContainer width="100%" height={280}>
              <BarChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="name" tick={{ fontSize: 12 }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
                <Tooltip />
                <Bar dataKey="value" fill="#5b6bf5" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </>
      )}
    </Layout>
  )
}
