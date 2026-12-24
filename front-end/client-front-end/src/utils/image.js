/**
 * 图片压缩工具：上传前将大图按最长边缩放并重新编码为 JPEG，显著减小体积、提升上传速度与成功率
 */

const MAX_UPLOAD_SIZE = 10 * 1024 * 1024

const isCompressibleImage = (file) => {
  if (!file || !file.type || !file.type.startsWith('image/')) return false
  // GIF（保留动图）与 SVG（矢量图）不压缩
  return file.type !== 'image/gif' && file.type !== 'image/svg+xml'
}

const loadImageElement = (file) =>
  new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file)
    const img = new Image()
    img.onload = () => {
      URL.revokeObjectURL(url)
      resolve(img)
    }
    img.onerror = () => {
      URL.revokeObjectURL(url)
      reject(new Error('图片解码失败'))
    }
    img.src = url
  })

/**
 * 压缩图片
 * @param {File} file 原始图片文件
 * @param {Object} options
 * @param {number} [options.maxDimension=1920] 最长边像素上限
 * @param {number} [options.maxSizeMB=2] 压缩后目标大小上限（MB）
 * @param {number} [options.quality=0.85] 初始 JPEG 质量
 * @param {number} [options.skipBelowKB=300] 小于该体积的图片直接原样上传
 * @returns {Promise<File>} 压缩后的 File（压缩失败或压缩后无收益时返回原文件）
 */
export const compressImage = async (file, options = {}) => {
  if (!isCompressibleImage(file)) return file

  const {
    maxDimension = 1920,
    maxSizeMB = 2,
    quality = 0.85,
    skipBelowKB = 300
  } = options

  if (file.size <= skipBelowKB * 1024) return file

  try {
    let source
    let width
    let height
    if (typeof createImageBitmap === 'function') {
      try {
        source = await createImageBitmap(file, { imageOrientation: 'from-image' })
      } catch (e) {
        source = await loadImageElement(file)
      }
    } else {
      source = await loadImageElement(file)
    }
    width = source.width || source.naturalWidth
    height = source.height || source.naturalHeight
    if (!width || !height) return file

    const maxBytes = maxSizeMB * 1024 * 1024
    let scale = Math.min(1, maxDimension / Math.max(width, height))
    let targetWidth = Math.max(1, Math.round(width * scale))
    let targetHeight = Math.max(1, Math.round(height * scale))
    let q = quality
    let blob = null

    for (let attempt = 0; attempt < 5; attempt++) {
      const canvas = document.createElement('canvas')
      canvas.width = targetWidth
      canvas.height = targetHeight
      const ctx = canvas.getContext('2d')
      if (!ctx) break
      // PNG 透明区域转 JPEG 时填充白色背景
      ctx.fillStyle = '#ffffff'
      ctx.fillRect(0, 0, targetWidth, targetHeight)
      ctx.drawImage(source, 0, 0, targetWidth, targetHeight)
      blob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/jpeg', q))
      if (!blob) break
      if (blob.size <= maxBytes) break
      if (q > 0.55) {
        q = Math.max(0.55, q - 0.1)
      } else if (Math.max(targetWidth, targetHeight) > 1080) {
        scale *= 0.75
        targetWidth = Math.max(1, Math.round(width * scale))
        targetHeight = Math.max(1, Math.round(height * scale))
      } else {
        break
      }
    }

    if (source && typeof source.close === 'function') {
      source.close()
    }

    if (!blob) return file
    // 压缩后反而变大且原图未超限时，使用原图
    if (blob.size >= file.size && file.size <= maxBytes) return file

    const baseName = (file.name || 'image').replace(/\.[^.]+$/, '') || 'image'
    return new File([blob], `${baseName}.jpg`, {
      type: 'image/jpeg',
      lastModified: Date.now()
    })
  } catch (error) {
    console.warn('图片压缩失败，使用原图上传', error)
    return file
  }
}

/**
 * 校验图片大小是否超过后端限制
 */
export const validateUploadSize = (file, maxSizeMB = 10) => {
  if (file && file.size > Math.min(maxSizeMB * 1024 * 1024, MAX_UPLOAD_SIZE)) {
    throw new Error(`图片大小不能超过${maxSizeMB}MB`)
  }
  return file
}

/**
 * 并发限制执行工具：最多同时运行 limit 个异步任务，保持结果顺序
 */
export const runWithConcurrency = async (items, limit, worker) => {
  const results = new Array(items.length)
  let cursor = 0

  const run = async () => {
    while (cursor < items.length) {
      const index = cursor++
      results[index] = await worker(items[index], index)
    }
  }

  const runners = Array.from({ length: Math.min(limit, items.length) }, () => run())
  await Promise.all(runners)
  return results
}
