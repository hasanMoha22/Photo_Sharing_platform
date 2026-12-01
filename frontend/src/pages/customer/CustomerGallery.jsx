import React, { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import toast from 'react-hot-toast'
import { galleryApi } from '../../api/galleryApi'
import { extractErrorMessage } from '../../api/client'
import LoadingSpinner from '../../components/LoadingSpinner'

const STORAGE_PREFIX = 'psp_gallery_access_'

export default function CustomerGallery() {
  const { shareToken } = useParams()
  const [galleryInfo, setGalleryInfo] = useState(null)
  const [accessToken, setAccessToken] = useState(() => sessionStorage.getItem(STORAGE_PREFIX + shareToken))
  const [photos, setPhotos] = useState(null)
  const [pin, setPin] = useState('')
  const [verifying, setVerifying] = useState(false)
  const [loadingInfo, setLoadingInfo] = useState(true)
  const [error, setError] = useState('')
  const [lightbox, setLightbox] = useState(null)

  useEffect(() => {
    galleryApi
      .getInfo(shareToken)
      .then(setGalleryInfo)
      .catch(() => setError('This gallery link is invalid or no longer available.'))
      .finally(() => setLoadingInfo(false))
  }, [shareToken])

  useEffect(() => {
    if (!accessToken) return
    galleryApi
      .getPhotos(shareToken, accessToken)
      .then((res) => setPhotos(res))
      .catch(() => {
        sessionStorage.removeItem(STORAGE_PREFIX + shareToken)
        setAccessToken(null)
      })
  }, [accessToken, shareToken])

  const onVerify = async (e) => {
    e.preventDefault()
    setVerifying(true)
    setError('')
    try {
      const { accessToken: token } = await galleryApi.verifyPin(shareToken, pin)
      sessionStorage.setItem(STORAGE_PREFIX + shareToken, token)
      setAccessToken(token)
    } catch (err) {
      const message = extractErrorMessage(err, 'Incorrect PIN. Please try again.')
      setError(message)
      toast.error(message)
    } finally {
      setVerifying(false)
    }
  }

  if (loadingInfo) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-950">
        <LoadingSpinner label="Loading gallery..." className="text-slate-300" />
      </div>
    )
  }

  if (!galleryInfo) {
    return (
      <div className="flex min-h-screen flex-col items-center justify-center gap-3 bg-slate-950 px-4 text-center text-white">
        <h1 className="text-xl font-semibold">Gallery not found</h1>
        <p className="max-w-sm text-sm text-slate-400">
          This link may be incorrect, or the gallery hasn't been published yet. Please check the link with your photographer.
        </p>
      </div>
    )
  }

  if (!photos) {
    // Step 1 + 2: title and PIN entry
    return (
      <div className="flex min-h-screen items-center justify-center bg-gradient-to-b from-slate-950 to-slate-900 px-4">
        <div className="w-full max-w-sm rounded-2xl border border-white/10 bg-white/5 p-8 text-center backdrop-blur">
          <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-2xl bg-white/10 text-2xl">📷</div>
          <h1 className="text-xl font-semibold text-white">{galleryInfo.eventName}</h1>
          <p className="mt-1 text-sm text-slate-400">Enter the PIN shared with you to view the photos.</p>

          <form onSubmit={onVerify} className="mt-6 space-y-3">
            <input
              value={pin}
              onChange={(e) => setPin(e.target.value)}
              inputMode="numeric"
              maxLength={8}
              placeholder="••••••"
              className="w-full rounded-xl border border-white/10 bg-white/10 px-4 py-3 text-center text-lg tracking-[0.5em] text-white placeholder-slate-500 outline-none focus:border-brand-400"
            />
            {error && <p className="text-sm text-red-400">{error}</p>}
            <button
              type="submit"
              disabled={verifying || pin.length < 4}
              className="w-full rounded-xl bg-white py-3 text-sm font-semibold text-slate-900 transition hover:bg-slate-100 disabled:opacity-50"
            >
              {verifying ? 'Verifying...' : 'View Gallery'}
            </button>
          </form>
        </div>
      </div>
    )
  }

  // Step 3: photo grid
  return (
    <div className="min-h-screen bg-slate-950 px-4 py-10 text-white sm:px-8">
      <div className="mx-auto max-w-6xl">
        <header className="mb-8 text-center">
          <h1 className="text-2xl font-bold">{photos.eventName}</h1>
          <p className="mt-1 text-sm text-slate-400">{photos.photos.length} photos</p>
        </header>

        {photos.photos.length === 0 ? (
          <p className="text-center text-slate-400">No photos have been published yet. Check back soon.</p>
        ) : (
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 md:grid-cols-4">
            {photos.photos.map((photo) => (
              <button
                key={photo.id}
                onClick={() => setLightbox(photo)}
                className="group overflow-hidden rounded-xl border border-white/10 bg-white/5"
              >
                <img
                  src={photo.url}
                  alt={photo.filename}
                  loading="lazy"
                  className="aspect-square w-full object-cover transition duration-300 group-hover:scale-105"
                />
              </button>
            ))}
          </div>
        )}
      </div>

      {lightbox && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/90 p-4"
          onClick={() => setLightbox(null)}
        >
          <img
            src={lightbox.url}
            alt={lightbox.filename}
            className="max-h-[90vh] max-w-[90vw] rounded-lg object-contain shadow-2xl"
          />
          <a
            href={lightbox.url}
            download
            onClick={(e) => e.stopPropagation()}
            className="absolute bottom-6 rounded-full bg-white px-5 py-2 text-sm font-medium text-slate-900"
          >
            Download
          </a>
          <button
            className="absolute top-4 right-4 text-2xl text-white/80 hover:text-white"
            onClick={() => setLightbox(null)}
            aria-label="Close"
          >
            ✕
          </button>
        </div>
      )}
    </div>
  )
}
