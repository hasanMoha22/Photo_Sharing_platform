import React from 'react'
import { Link } from 'react-router-dom'

export default function EventCard({ event, basePath = '/admin/events' }) {
  return (
    <Link
      to={`${basePath}/${event.id}`}
      className="block rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md"
    >
      <div className="flex items-start justify-between">
        <h3 className="text-base font-semibold text-slate-800">{event.name}</h3>
        {event.galleryPublished && (
          <span className="rounded-full bg-green-100 px-2.5 py-0.5 text-xs font-medium text-green-700">
            Published
          </span>
        )}
      </div>
      <p className="mt-1 text-sm text-slate-500">{event.location || 'No location set'}</p>
      <p className="text-xs text-slate-400">{event.eventDate}</p>
      <div className="mt-4 flex gap-4 text-xs text-slate-500">
        <span>{event.totalPhotos} photos</span>
        <span>{event.selectedPhotos} selected</span>
        <span>{event.totalMembers} members</span>
      </div>
    </Link>
  )
}
