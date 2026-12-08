import { useState } from "react"

/**
 * An <img> that shows `fallback` instead when there is no picture or it can't be loaded
 * (for example an old upload that was deleted from the server), so there is never an empty box.
 */
function SafeImage({ src, fallback = null, alt = "", ...props }) {
  const [failedSrc, setFailedSrc] = useState(null)

  if (!src || failedSrc === src) return fallback
  return <img src={src} alt={alt} onError={() => setFailedSrc(src)} {...props} />
}

export default SafeImage
