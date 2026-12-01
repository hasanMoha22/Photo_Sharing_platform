import React, { useState } from 'react'
import PhotoCard from './PhotoCard'
import EmptyState from './EmptyState'

export default function PhotoGrid({ photos, selectable, onToggleSelect, emptyLabel = 'No photos yet' }) {
  const [lightboxPhoto, setLightboxPhoto] = useState(null)

  if (!photos || photos.length === 0) {
    return <EmptyState title={emptyLabel} description="Photos will appear here once uploaded." />
  }

  return (
    <>
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5">
        {photos.map((photo) => (
          <PhotoCard
            key={photo.id}
            photo={photo}
            selectable={selectable}
            onToggleSelect={onToggleSelect}
            onClick={() => setLightboxPhoto(photo)}
          />
        ))}
      </div>

      {lightboxPhoto && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4"
          onClick={() => setLightboxPhoto(null)}
        >
          <img
            src={lightboxPhoto.url}
            alt={lightboxPhoto.filename}
            className="max-h-[90vh] max-w-[90vw] rounded-lg object-contain shadow-2xl"
          />
          <button
            className="absolute top-4 right-4 text-2xl text-white/80 hover:text-white"
            onClick={() => setLightboxPhoto(null)}
            aria-label="Close preview"
          >
            ✕
          </button>
        </div>
      )}
    </>
  )
}
