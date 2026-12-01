import React, { useCallback, useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import Layout from '../../components/Layout'
import LoadingSpinner from '../../components/LoadingSpinner'
import ErrorMessage from '../../components/ErrorMessage'
import PhotoGrid from '../../components/PhotoGrid'
import UploadDropzone from '../../components/UploadDropzone'
import Pagination from '../../components/Pagination'
import { eventApi } from '../../api/eventApi'
import { extractErrorMessage } from '../../api/client'

export default function TeamEventDetail() {
  const { id } = useParams()
  const [event, setEvent] = useState(null)
  const [photos, setPhotos] = useState(null)
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const loadPhotos = useCallback(() => {
    return eventApi.myPhotos(id, { page, size: 24 }).then(setPhotos)
  }, [id, page])

  useEffect(() => {
    setLoading(true)
    Promise.all([eventApi.get(id).then(setEvent), loadPhotos()])
      .catch((err) => setError(extractErrorMessage(err, 'Could not load event')))
      .finally(() => setLoading(false))
  }, [id, loadPhotos])

  if (loading) return <Layout><LoadingSpinner /></Layout>
  if (error) return <Layout><ErrorMessage message={error} /></Layout>
  if (!event) return null

  return (
    <Layout>
      <h1 className="text-2xl font-bold text-slate-800">{event.name}</h1>
      <p className="mb-6 text-sm text-slate-500">{event.location} · {event.eventDate}</p>

      <h2 className="mb-3 text-sm font-semibold text-slate-700">Upload Photos</h2>
      <UploadDropzone eventId={id} onUploaded={loadPhotos} />

      <h2 className="mb-3 mt-8 text-sm font-semibold text-slate-700">My Uploads</h2>
      {photos && <PhotoGrid photos={photos.content} emptyLabel="You haven't uploaded any photos yet" />}
      {photos && <Pagination page={photos.page} totalPages={photos.totalPages} onPageChange={setPage} />}
    </Layout>
  )
}
