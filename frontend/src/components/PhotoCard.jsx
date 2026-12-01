import React from 'react'

export default function PhotoCard({ photo, selectable, onToggleSelect, onClick }) {
  return (
    <div className="group relative overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
      <button type="button" onClick={onClick} className="block w-full">
        <img
          src={photo.url}
          alt={photo.filename}
          loading="lazy"
          className="aspect-square w-full object-cover transition group-hover:opacity-90"
        />
      </button>

      {selectable && (
        <label className="absolute top-2 left-2 flex h-6 w-6 cursor-pointer items-center justify-center rounded-md bg-white/90 shadow">
          <input
            type="checkbox"
            checked={!!photo.selected}
            onChange={(e) => onToggleSelect(photo.id, e.target.checked)}
            className="h-4 w-4 accent-brand-600"
          />
        </label>
      )}

      {photo.selected && (
        <span className="absolute top-2 right-2 rounded-full bg-brand-600 px-2 py-0.5 text-[10px] font-medium text-white">
          Selected
        </span>
      )}

      <div className="p-2">
        <p className="truncate text-xs font-medium text-slate-600">{photo.filename}</p>
        <p className="truncate text-[11px] text-slate-400">by {photo.uploaderName}</p>
      </div>
    </div>
  )
}
