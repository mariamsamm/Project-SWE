import { useLayoutEffect, useState } from "react"

/**
 * The glass "pill" behind the selected tab or category.
 * It measures the selected button and slides there, so changing the
 * selection glides smoothly (like TickPick's Buy / Sell / Create).
 *
 * containerRef: the element the buttons sit in (position: relative)
 * itemRefs:     ref holding an array of the buttons
 * index:        which button is selected (-1 hides the pill)
 */
function SlidingPill({ containerRef, itemRefs, index, className }) {
  const [box, setBox] = useState(null)
  const [animate, setAnimate] = useState(false)

  useLayoutEffect(() => {
    let frame = 0
    let observer = null

    function measure() {
      const item = itemRefs.current[index]
      if (index < 0) return setBox(null)
      // The buttons may not be on the page yet: try again on the next frame.
      if (!item) {
        frame = requestAnimationFrame(measure)
        return
      }
      setBox({ x: item.offsetLeft, y: item.offsetTop, width: item.offsetWidth, height: item.offsetHeight })

      // Measure again whenever the bar changes size (window resize, fonts loading).
      if (!observer) {
        observer = new ResizeObserver(() => measure())
        observer.observe(containerRef.current ?? item.parentElement)
      }
    }

    measure()
    return () => {
      cancelAnimationFrame(frame)
      observer?.disconnect()
    }
  }, [containerRef, itemRefs, index])

  // No slide on the very first paint, only when the selection changes.
  useLayoutEffect(() => {
    if (!box || animate) return
    const frame = requestAnimationFrame(() => setAnimate(true))
    return () => cancelAnimationFrame(frame)
  }, [box, animate])

  if (!box) return null

  return (
    <span
      aria-hidden="true"
      className={animate ? `${className} is-animated` : className}
      style={{
        width: box.width,
        height: box.height,
        transform: `translate(${box.x}px, ${box.y}px)`,
      }}
    />
  )
}

export default SlidingPill
