import React, { useEffect, useState } from 'react'
import Layout from '../../components/Layout'
import EventCard from '../../components/EventCard'
import EmptyState from '../../components/EmptyState'
import LoadingSpinner from '../../components/LoadingSpinner'
import ErrorMessage from '../../components/ErrorMessage'
import Pagination from '../../components/Pagination'
import { eventApi } from '../../api/eventApi'
import { extractErrorMessage } from '../../api/client'

export default function TeamEvents() {
  const [data, setData] = useState(null)
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    setLoading(true)
    eventApi
      .myAssignedEvents({ page, size: 12 })
      .then(setData)
      .catch((err) => setError(extractErrorMessage(err, 'Could not load your events')))
      .finally(() => setLoading(false))
  }, [page])

  return (
    <Layout>
      <h1 className="mb-6 text-2xl font-bold text-slate-800">My Events</h1>

      {loading && <LoadingSpinner />}
      {error && <ErrorMessage message={error} />}

      {data && data.content.length === 0 && (
        <EmptyState title="No events assigned yet" description="Once an Admin assigns you to an event, it will show up here." />
      )}

      {data && data.content.length > 0 && (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {data.content.map((event) => (
              <EventCard key={event.id} event={event} basePath="/team/events" />
            ))}
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
        </>
      )}
    </Layout>
  )
}
