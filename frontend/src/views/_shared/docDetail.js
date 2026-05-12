import dayjs from 'dayjs'

export const escapeHtml = (str) => {
  return String(str)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#039;')
}

export const hasHtml = (text) => {
  return /<\/?[a-z][\s\S]*>/i.test(String(text || ''))
}

export const renderDocHtml = (content) => {
  if (!content) return '<p>—</p>'
  if (hasHtml(content)) return String(content)
  const paragraphs = String(content)
    .split(/\r?\n+/)
    .map(s => s.trim())
    .filter(Boolean)
    .map(p => `<p>${escapeHtml(p)}</p>`)
    .join('')
  return paragraphs || '<p>—</p>'
}

export const formatDate = (date) => {
  if (!date) return '-'
  const d = dayjs(date)
  if (!d.isValid()) return String(date)
  return d.format('YYYY-MM-DD')
}

export const formatDateTime = (date) => {
  if (!date) return '-'
  const d = dayjs(date)
  if (!d.isValid()) return String(date)
  return d.format('YYYY-MM-DD HH:mm')
}

export const getFileNameFromUrl = (url) => {
  try {
    const u = new URL(url)
    const name = u.pathname.split('/').pop() || '附件'
    return decodeURIComponent(name)
  } catch {
    const parts = String(url).split('/')
    return parts[parts.length - 1] || '附件'
  }
}

export const normalizeAttachments = (item) => {
  if (!item) return []
  const raw = item.attachments || item.attachment
  if (!raw) return []
  if (typeof raw === 'string' && (raw.startsWith('http://') || raw.startsWith('https://'))) {
    return [{ name: getFileNameFromUrl(raw), url: raw }]
  }
  try {
    const arr = typeof raw === 'string' ? JSON.parse(raw) : raw
    if (Array.isArray(arr)) {
      return arr
        .map((a) => {
          const url = a?.url || a?.href || a?.link
          if (!url) return null
          const name = a?.name || a?.title || getFileNameFromUrl(url)
          return { name, url }
        })
        .filter(Boolean)
    }
    if (typeof arr === 'object') {
      const url = arr?.url || arr?.href || arr?.link
      if (!url) return []
      return [{ name: arr?.name || arr?.title || getFileNameFromUrl(url), url }]
    }
  } catch {}
  return []
}

