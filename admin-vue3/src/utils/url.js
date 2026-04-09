const BACKEND_ORIGIN = import.meta.env.VITE_BACKEND_URL || ''

export function fixUrl(url) {
  if (!url) return ''
  if (url.startsWith('http://') || url.startsWith('https://')) return url
  return BACKEND_ORIGIN + url
}
