import React, { useEffect, useState, useCallback } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import Layout from '../../components/Layout'
import LoadingSpinner from '../../components/LoadingSpinner'
import ErrorMessage from '../../components/ErrorMessage'
import PhotoGrid from '../../components/PhotoGrid'
import GalleryCard from '../../components/GalleryCard'
import Button from '../../components/Button'
import Input from '../../components/Input'
import Modal from '../../components/Modal'
import ConfirmDialog from '../../components/ConfirmDialog'
import Pagination from '../../components/Pagination'
import { eventApi } from '../../api/eventApi'
import { photoApi } from '../../api/photoApi'
import { galleryApi } from '../../api/galleryApi'
import { extractErrorMessage } from '../../api/client'

const TABS = ['Overview', 'Team', 'Photos', 'Gallery']

export default function AdminEventDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [event, setEvent] = useState(null)
  const [members, setMembers] = useState([]);
  const [photos, setPhotos] = useState(null)
  const [photoPage, setPhotoPage] = useState(0)
  const [selectedFilter, setSelectedFilter] = useState('')
  const [tab, setTab] = useState('Overview')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [addMemberOpen, setAddMemberOpen] = useState(false)
  const [deleteOpen, setDeleteOpen] = useState(false)
  const [gallery, setGallery] = useState(null)
  const [pinModalOpen, setPinModalOpen] = useState(false)
  const [publishing, setPublishing] = useState(false)

  const { register: registerMember, handleSubmit: handleMemberSubmit, reset: resetMember } = useForm()
  const { register: registerPin, handleSubmit: handlePinSubmit, formState: { errors: pinErrors } } = useForm()

  const loadEvent = useCallback(() => {
    return eventApi.get(id).then(setEvent)
  }, [id])

  const loadMembers = useCallback(() => {
    return eventApi.listMembers(id).then(setMembers)
  }, [id])

  const loadPhotos = useCallback(() => {
    const params = { page: photoPage, size: 24 }
    if (selectedFilter) params.selected = selectedFilter === 'selected'
    return eventApi.listPhotosForAdmin(id, params).then(setPhotos)
  }, [id, photoPage, selectedFilter])

  useEffect(() => {
    setLoading(true)
    Promise.all([loadEvent(), loadMembers(), loadPhotos(), galleryApi.getForEvent(id).then(setGallery)])
      .catch((err) => setError(extractErrorMessage(err, 'Could not load event')))
      .finally(() => setLoading(false))
  }, [loadEvent, loadMembers, loadPhotos, id])

  useEffect(() => {
    if (tab === 'Photos') loadPhotos()
  }, [tab, loadPhotos])

  const onAddMember = async (data) => {
    try {
      await eventApi.addMember(id, data.email)
      toast.success('Team member added')
      resetMember()
      setAddMemberOpen(false)
      loadMembers()
      loadEvent()
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Could not add team member'))
    }
  }

  const onRemoveMember = async (userId) => {
    try {
      await eventApi.removeMember(id, userId)
      toast.success('Team member removed')
      loadMembers()
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Could not remove team member'))
    }
  }

  const onToggleSelect = async (photoId, selected) => {
    // optimistic update
    setPhotos((prev) => ({
      ...prev,
      content: prev.content.map((p) => (p.id === photoId ? { ...p, selected } : p)),
    }))
    try {
      await photoApi.setSelection(photoId, selected)
      loadEvent()
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Could not update selection'))
      loadPhotos()
    }
  }

  const onDeleteEvent = async () => {
    try {
      await eventApi.remove(id)
      toast.success('Event deleted')
      navigate('/admin/events')
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Could not delete event'))
      setDeleteOpen(false)
    }
  }

  const onCreateGallery = async (data) => {
    try {
      const created = await galleryApi.create(id, data.pin)
      setGallery(created)
      toast.success('Gallery created — publish it once you are happy with your selection')
      setPinModalOpen(false)
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Could not create gallery'))
    }
  }

  const onPublish = async () => {
    if (!gallery) return
    setPublishing(true)
    try {
      const updated = await galleryApi.publish(gallery.galleryId)
      setGallery(updated)
      toast.success('Gallery published! Share the link with your customer.')
      loadEvent()
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Could not publish — make sure at least one photo is selected'))
    } finally {
      setPublishing(false)
    }
  }

  if (loading) return <Layout><LoadingSpinner /></Layout>
  if (error) return <Layout><ErrorMessage message={error} /></Layout>
  if (!event) return null

  return (
    <Layout>
      <div className="mb-6 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-800">{event.name}</h1>
          <p className="text-sm text-slate-500">{event.location} · {event.eventDate}</p>
        </div>
        <Button variant="danger" onClick={() => setDeleteOpen(true)}>Delete Event</Button>
      </div>

      <div className="mb-6 flex gap-1 border-b border-slate-200">
        {TABS.map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={`px-4 py-2 text-sm font-medium transition ${
              tab === t ? 'border-b-2 border-brand-600 text-brand-700' : 'text-slate-500 hover:text-slate-700'
            }`}
          >
            {t}
          </button>
        ))}
      </div>

      {tab === 'Overview' && (
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
          <Stat label="Total Photos" value={event.totalPhotos} />
          <Stat label="Selected" value={event.selectedPhotos} />
          <Stat label="Team Members" value={event.totalMembers} />
          <Stat label="Gallery" value={event.galleryPublished ? 'Published' : 'Not published'} />
        </div>
      )}

      {tab === 'Team' && (
        <div>
          <div className="mb-4 flex justify-end">
            <Button onClick={() => setAddMemberOpen(true)}>+ Add Team Member</Button>
          </div>
          <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
            <table className="w-full text-sm">
              <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Name</th>
                  <th className="px-4 py-3">Email</th>
                  <th className="px-4 py-3">Assigned</th>
                  <th className="px-4 py-3" />
                </tr>
              </thead>
              <tbody>
                {members.map((m) => (
                  <tr key={m.id} className="border-t border-slate-100">
                    <td className="px-4 py-3">{m.name}</td>
                    <td className="px-4 py-3 text-slate-500">{m.email}</td>
                    <td className="px-4 py-3 text-slate-400">{new Date(m.assignedAt).toLocaleDateString()}</td>
                    <td className="px-4 py-3 text-right">
                      <button onClick={() => onRemoveMember(m.userId)} className="text-xs font-medium text-red-600 hover:underline">
                        Remove
                      </button>
                    </td>
                  </tr>
                ))}
                {members.length === 0 && (
                  <tr><td colSpan={4} className="px-4 py-6 text-center text-slate-400">No team members assigned yet.</td></tr>
                )}
              </tbody>
            </table>
          </div>

          <Modal open={addMemberOpen} onClose={() => setAddMemberOpen(false)} title="Add Team Member">
            <form onSubmit={handleMemberSubmit(onAddMember)} className="space-y-4">
              <Input label="Team member email" type="email" {...registerMember('email', { required: true })} placeholder="photographer@trizenai-demo.com" />
              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="secondary" onClick={() => setAddMemberOpen(false)}>Cancel</Button>
                <Button type="submit">Add</Button>
              </div>
            </form>
          </Modal>
        </div>
      )}

      {tab === 'Photos' && (
        <div>
          <div className="mb-4 flex justify-end gap-2">
            <select
              value={selectedFilter}
              onChange={(e) => { setPhotoPage(0); setSelectedFilter(e.target.value) }}
              className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="">All photos</option>
              <option value="selected">Selected only</option>
              <option value="unselected">Unselected only</option>
            </select>
          </div>
          {photos && <PhotoGrid photos={photos.content} selectable onToggleSelect={onToggleSelect} emptyLabel="No photos uploaded yet" />}
          {photos && <Pagination page={photos.page} totalPages={photos.totalPages} onPageChange={setPhotoPage} />}
        </div>
      )}

      {tab === 'Gallery' && (
        <div className="max-w-md">
          {!gallery && !event.galleryPublished && (
            <div className="rounded-2xl border border-slate-200 bg-white p-6 text-center shadow-sm">
              <p className="mb-4 text-sm text-slate-600">
                Create a gallery once you have selected the photos you want to share ({event.selectedPhotos} selected).
              </p>
              <Button onClick={() => setPinModalOpen(true)} disabled={event.selectedPhotos === 0}>
                Create Gallery
              </Button>
              {event.selectedPhotos === 0 && (
                <p className="mt-2 text-xs text-amber-600">Select at least one photo in the Photos tab first.</p>
              )}
            </div>
          )}

          {gallery && (
            <GalleryCard shareToken={gallery.shareToken} published={gallery.published} onPublish={onPublish} publishing={publishing} />
          )}

          <Modal open={pinModalOpen} onClose={() => setPinModalOpen(false)} title="Set Gallery PIN">
            <form onSubmit={handlePinSubmit(onCreateGallery)} className="space-y-4">
              <Input
                label="4-8 digit PIN"
                inputMode="numeric"
                error={pinErrors.pin?.message}
                {...registerPin('pin', {
                  required: 'PIN is required',
                  pattern: { value: /^[0-9]{4,8}$/, message: 'PIN must be 4-8 digits' },
                })}
              />
              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="secondary" onClick={() => setPinModalOpen(false)}>Cancel</Button>
                <Button type="submit">Create Gallery</Button>
              </div>
            </form>
          </Modal>
        </div>
      )}

      <ConfirmDialog
        open={deleteOpen}
        title="Delete this event?"
        message="This will permanently delete the event and cannot be undone."
        confirmLabel="Delete"
        danger
        onConfirm={onDeleteEvent}
        onCancel={() => setDeleteOpen(false)}
      />
    </Layout>
  )
}

function Stat({ label, value }) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
      <p className="text-xs font-medium text-slate-500">{label}</p>
      <p className="mt-1 text-lg font-bold text-slate-800">{value}</p>
    </div>
  )
}
