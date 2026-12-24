let timer = null
export function toast(message, type = 'info') {
  let el = document.getElementById('app-toast')
  if (!el) {
    el = document.createElement('div')
    el.id = 'app-toast'
    document.body.appendChild(el)
  }
  el.textContent = message
  el.className = 'toast ' + (type === 'error' ? 'toast-error' : 'toast-ok')
  el.style.display = 'block'
  clearTimeout(timer)
  timer = setTimeout(() => { el.style.display = 'none' }, 2600)
}

export function confirmDo(message) {
  return window.confirm(message)
}
