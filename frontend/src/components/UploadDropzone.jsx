import React, { useCallback, useRef, useState } from 'react'
import { photoApi } from '../api/photoApi'
import { extractErrorMessage } from '../api/client'
import toast from 'react-hot-toast'

const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp']

/**
 * Drag-and-drop / file-picker uploader. Each file gets its own progress bar,
 * success/fail status, and a retry button on failure.
 */
export default function UploadDropzone({ eventId, onUploaded }) {
  const [items, setItems] = useState([]) // { id, file, progress, status: 'pending'|'uploading'|'done'|'error', error }
  const [dragActive, setDragActive] = useState(false)
  const inputRef = useRef(null)

  const addFiles = useCallback((fileList) => {
    const files = Array.from(fileList);
    const newItems = files.map((file) => ({
      id: `${file.name}-${file.size}-${Date.now()}-${Math.random()}`,
      file,
      progress: 0,
      status: ALLOWED_TYPES.includes(file.type) ? 'pending' : 'error',
      error: ALLOWED_TYPES.includes(file.type) ? null : 'Unsupported file type',
    }))
    setItems((prev) => [...prev, ...newItems])
    newItems.filter((i) => i.status === 'pending').forEach(uploadItem)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [eventId])

  const uploadItem = async (item) => {
    setItems((prev) => prev.map((i) => (i.id === item.id ? { ...i, status: 'uploading', error: null } : i)))
    try {
      const uploaded = await photoApi.upload(eventId, [item.file], (pct) => {
        setItems((prev) => prev.map((i) => (i.id === item.id ? { ...i, progress: pct } : i)))
      })
      setItems((prev) => prev.map((i) => (i.id === item.id ? { ...i, status: 'done', progress: 100 } : i)))
      toast.success(`${item.file.name} uploaded`)
      onUploaded?.(uploaded)
    } catch (err) {
      const message = extractErrorMessage(err, 'Upload failed')
      setItems((prev) => prev.map((i) => (i.id === item.id ? { ...i, status: 'error', error: message } : i)))
      toast.error(`${item.file.name}: ${message}`)
    }
  }

  const retry = (item) => uploadItem(item)
  const remove = (id) => setItems((prev) => prev.filter((i) => i.id !== id))

  return (
    <div>
      <div
        onDragOver={(e) => { e.preventDefault(); setDragActive(true) }}
        onDragLeave={() => setDragActive(false)}
        onDrop={(e) => {
          e.preventDefault()
          setDragActive(false)
          addFiles(e.dataTransfer.files)
        }}
        onClick={() => inputRef.current?.click()}
        className={`flex cursor-pointer flex-col items-center justify-center rounded-2xl border-2 border-dashed p-10 text-center transition
          ${dragActive ? 'border-brand-500 bg-brand-50' : 'border-slate-300 bg-white hover:bg-slate-50'}`}
      >
        <p className="text-sm font-medium text-slate-700">Drag and drop photos here, or click to browse</p>
        <p className="mt-1 text-xs text-slate-400">JPEG, PNG, or WEBP — up to 10MB each</p>
        <input
          ref={inputRef}
          type="file"
          multiple
          accept="image/jpeg,image/png,image/webp"
          className="hidden"
          onChange={(e) => e.target.files && addFiles(e.target.files)}
        />
      </div>

      {items.length > 0 && (
        <ul className="mt-4 space-y-2">
          {items.map((item) => (
            <li key={item.id} className="flex items-center gap-3 rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm">
              <span className="flex-1 truncate">{item.file.name}</span>

              {item.status === 'uploading' && (
                <div className="h-1.5 w-24 overflow-hidden rounded-full bg-slate-200">
                  <div className="h-full bg-brand-500 transition-all" style={{ width: `${item.progress}%` }} />
                </div>
              )}
              {item.status === 'done' && <span className="text-xs font-medium text-green-600">Uploaded</span>}
              {item.status === 'error' && (
                <>
                  <span className="text-xs font-medium text-red-600">{item.error}</span>
                  <button onClick={() => retry(item)} className="text-xs font-medium text-brand-600 hover:underline">
                    Retry
                  </button>
                </>
              )}
              <button onClick={() => remove(item.id)} className="text-slate-400 hover:text-slate-600" aria-label="Remove">
                ✕
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
