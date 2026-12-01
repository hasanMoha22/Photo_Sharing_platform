import React, { useEffect, useState } from 'react'
import Layout from '../../components/Layout'
import StatsCard from '../../components/StatsCard'
import LoadingSpinner from '../../components/LoadingSpinner'
import ErrorMessage from '../../components/ErrorMessage'
import { eventApi } from '../../api/eventApi'
import { extractErrorMessage } from '../../api/client'

export default function TeamDashboard() {
  const [events, setEvents] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    eventApi
      .myAssignedEvents({ page: 0, size: 50 })
      .then(setEvents)
      .catch((err) => setError(extractErrorMessage(err, 'Could not load your events')))
      .finally(() => setLoading(false))
  }, [])

  if (loading) return <Layout><LoadingSpinner /></Layout>
  if (error) return <Layout><ErrorMessage message={error} /></Layout>

  const totalPhotosUploaded = (events?.content || []).reduce((sum, e) => sum + (e.totalPhotos || 0), 0)

  return (
    <Layout>
      <h1 className="mb-6 text-2xl font-bold text-slate-800">My Dashboard</h1>
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <StatsCard label="Assigned Events" value={events?.totalElements ?? 0} />
        <StatsCard label="Total Uploaded (across events)" value={totalPhotosUploaded} />
      </div>

      <h2 className="mb-3 mt-8 text-sm font-semibold text-slate-700">Recent Events</h2>
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {(events?.content || []).slice(0, 6).map((event) => (
          <a
            key={event.id}
            href={`/team/events/${event.id}`}
            className="block rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md"
          >
            <h3 className="text-base font-semibold text-slate-800">{event.name}</h3>
            <p className="mt-1 text-sm text-slate-500">{event.location}</p>
          </a>
        ))}
      </div>
    </Layout>
  )
}
