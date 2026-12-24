export function clean(obj) {
  const out = {}
  for (const [k, v] of Object.entries(obj || {})) {
    if (v === '' || v === undefined) continue
    if (Array.isArray(v) && v.length === 0) continue
    out[k] = v
  }
  return out
}

export function num(v) {
  if (v === '' || v === null || v === undefined) return undefined
  const n = Number(v)
  return Number.isNaN(n) ? undefined : n
}

export function splitIds(v) {
  return String(v || '')
    .split(/[,，\s]+/)
    .map((s) => s.trim())
    .filter(Boolean)
    .map(Number)
    .filter((n) => !Number.isNaN(n))
}

export function fmt(v) {
  if (!v) return ''
  return String(v).replace('T', ' ').slice(0, 19)
}

export function pageParams(p) {
  const params = { current: p.current || 1, size: p.size || 10 }
  if (p.keyword) params.keyword = p.keyword
  return params
}
