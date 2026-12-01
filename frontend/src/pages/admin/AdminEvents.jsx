import React, { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import Layout from '../../components/Layout'
import EventCard from '../../components/EventCard'
import EmptyState from '../../components/EmptyState'
import LoadingSpinner from '../../components/LoadingSpinner'
import ErrorMessage from '../../components/ErrorMessage'
import Modal from '../../components/Modal'
import Input from '../../components/Input'
import Button from '../../components/Button'
import Pagination from '../../components/Pagination'
import { eventApi } from '../../api/eventApi'
import { extractErrorMessage } from '../../api/client'

export default function AdminEvents() {
  const [data, setData] = useState(null)
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [modalOpen, setModalOpen] = useState(false)

  const { register, handleSubmit, reset, setValue, formState: { errors, isSubmitting } } = useForm()

  const load = () => {
    setLoading(true)
    eventApi
      .list({ page, size: 12, search: search || undefined })
      .then(setData)
      .catch((err) => setError(extractErrorMessage(err, 'Could not load events')))
      .finally(() => setLoading(false))
  }

  useEffect(load, [page, search])

  const onCreate = async (formData) => {
    try {
      await eventApi.create(formData)
      toast.success('Event created')
      reset()
      setModalOpen(false)
      setPage(0)
      load()
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Could not create event'))
    }
  }

  const onFormSubmit = (event) => {
    const submittedValues = new FormData(event.currentTarget)
    for (const field of ['name', 'description', 'eventDate', 'location']) {
      setValue(field, submittedValues.get(field) || '')
    }
    void handleSubmit(onCreate)(event)
  }

  return (
    <Layout>
      <div className="mb-6 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <h1 className="text-2xl font-bold text-slate-800">Events</h1>
        <div className="flex gap-2">
          <input
            placeholder="Search events..."
            value={search}
            onChange={(e) => { setPage(0); setSearch(e.target.value) }}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm shadow-sm focus:border-brand-500 focus:ring-2 focus:ring-brand-100"
          />
          <Button onClick={() => setModalOpen(true)}>+ New Event</Button>
        </div>
      </div>

      {loading && <LoadingSpinner />}
      {error && <ErrorMessage message={error} />}

      {data && data.content.length === 0 && (
        <EmptyState
          title="No events yet"
          description="Create your first event to start collecting photos from your team."
          action={<Button onClick={() => setModalOpen(true)}>+ New Event</Button>}
        />
      )}

      {data && data.content.length > 0 && (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {data.content.map((event) => (
              <EventCard key={event.id} event={event} />
            ))}
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
        </>
      )}

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title="Create Event">
        <form onSubmit={onFormSubmit} autoComplete="on" className="space-y-4">
          <Input label="Event name" error={errors.name?.message} {...register('name', { required: 'Name is required' })} />
          <Input label="Description" {...register('description')} />
          <Input label="Event date" type="date" error={errors.eventDate?.message} {...register('eventDate', { required: 'Date is required' })} />
          <Input label="Location" {...register('location')} />
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="secondary" onClick={() => setModalOpen(false)}>Cancel</Button>
            <Button type="submit" loading={isSubmitting}>Create</Button>
          </div>
        </form>
      </Modal>
    </Layout>
  )
}
