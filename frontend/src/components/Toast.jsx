import { createContext, useContext, useMemo, useState } from 'react'

const ToastContext = createContext(null)

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])

  const api = useMemo(
    () => ({
      show(message, tone = 'info') {
        const id = Date.now() + Math.random()
        setToasts((current) => [...current, { id, message, tone }])
        setTimeout(() => {
          setToasts((current) => current.filter((toast) => toast.id !== id))
        }, 3500)
      },
    }),
    [],
  )

  return (
    <ToastContext.Provider value={api}>
      {children}
      <div className="pointer-events-none fixed right-4 top-4 z-50 space-y-2">
        {toasts.map((toast) => (
          <div
            key={toast.id}
            className={`pointer-events-auto rounded-md border px-4 py-2 text-sm shadow-card ${
              toast.tone === 'error'
                ? 'border-red-200 bg-white text-red-800'
                : toast.tone === 'success'
                  ? 'border-brand-teal/40 bg-white text-brand-ink'
                  : 'border-brand-ink/10 bg-white text-brand-ink'
            }`}
          >
            {toast.message}
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  )
}

export function useToast() {
  const value = useContext(ToastContext)
  if (!value) {
    throw new Error('useToast must be used within ToastProvider')
  }
  return value
}
