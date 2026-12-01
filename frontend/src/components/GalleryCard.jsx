import React from 'react'

export default function GalleryCard({ shareToken, published, onPublish, publishing }) {
  const url = `${window.location.origin}/gallery/${shareToken}`
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-center justify-between">
        <h3 className="text-sm font-semibold text-slate-800">Gallery</h3>
        <span
          className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${
            published ? 'bg-green-100 text-green-700' : 'bg-amber-100 text-amber-700'
          }`}
        >
          {published ? 'Published' : 'Draft'}
        </span>
      </div>
      <div className="mt-3 flex items-center gap-2">
        <input
          readOnly
          value={url}
          className="flex-1 truncate rounded-lg border border-slate-200 bg-slate-50 px-3 py-2 text-xs text-slate-600"
        />
        <button
          onClick={() => navigator.clipboard.writeText(url)}
          className="rounded-lg border border-slate-300 px-3 py-2 text-xs font-medium text-slate-600 hover:bg-slate-50"
        >
          Copy
        </button>
      </div>
      {!published && (
        <button
          onClick={onPublish}
          disabled={publishing}
          className="mt-4 w-full rounded-lg bg-brand-600 px-4 py-2 text-sm font-medium text-white hover:bg-brand-700 disabled:opacity-50"
        >
          {publishing ? 'Publishing...' : 'Publish Gallery'}
        </button>
      )}
    </div>
  )
}
