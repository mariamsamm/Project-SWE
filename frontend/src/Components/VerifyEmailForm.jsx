import { useEffect, useRef, useState } from "react"
import { resendCode, verifyEmail } from "../services/authService"

const LENGTH = 6
const RESEND_WAIT = 60 // seconds, same as the backend limit

// "Enter the 6-digit code" screen: one box per digit.
// Used by the Signup page and by the Login form.
function VerifyEmailForm({ email, onVerified, onBack, idPrefix = "verify", justSent = true }) {
  const [digits, setDigits] = useState(Array(LENGTH).fill(""))
  const [error, setError] = useState("")
  const [info, setInfo] = useState("")
  const [busy, setBusy] = useState(false)
  const [wait, setWait] = useState(justSent ? RESEND_WAIT : 0)
  const boxes = useRef([])
  const code = digits.join("")

  useEffect(() => {
    boxes.current[0]?.focus()
  }, [])

  useEffect(() => {
    if (wait <= 0) return undefined
    const timer = setTimeout(() => setWait((seconds) => seconds - 1), 1000)
    return () => clearTimeout(timer)
  }, [wait])

  // Puts digits into the boxes starting at "start" (works for typing one digit or pasting all six)
  function fill(start, text) {
    const clean = text.replace(/\D/g, "").slice(0, LENGTH - start)
    if (!clean) return
    const next = [...digits]
    clean.split("").forEach((digit, i) => {
      next[start + i] = digit
    })
    setDigits(next)
    setError("")
    boxes.current[Math.min(start + clean.length, LENGTH - 1)]?.focus()
  }

  function handleKeyDown(index, event) {
    if (event.key === "Backspace" && !digits[index] && index > 0) {
      event.preventDefault()
      const next = [...digits]
      next[index - 1] = ""
      setDigits(next)
      boxes.current[index - 1]?.focus()
    } else if (event.key === "ArrowLeft" && index > 0) {
      boxes.current[index - 1]?.focus()
    } else if (event.key === "ArrowRight" && index < LENGTH - 1) {
      boxes.current[index + 1]?.focus()
    }
  }

  function handleChange(index, event) {
    const value = event.target.value
    if (value === "") {
      const next = [...digits]
      next[index] = ""
      setDigits(next)
      return
    }
    // Typing in a full box replaces its digit
    fill(index, value.slice(-1) === digits[index] ? value.slice(0, 1) : value.slice(-1))
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setBusy(true)
    setError("")
    setInfo("")
    try {
      const session = await verifyEmail(email, code)
      onVerified(session)
    } catch (caught) {
      setError(caught.message)
      setDigits(Array(LENGTH).fill(""))
      boxes.current[0]?.focus()
      setBusy(false)
    }
  }

  async function handleResend() {
    setError("")
    setInfo("")
    try {
      await resendCode(email)
      setDigits(Array(LENGTH).fill(""))
      setWait(RESEND_WAIT)
      setInfo("A new code is on its way. Check your inbox and spam folder.")
      boxes.current[0]?.focus()
    } catch (caught) {
      setError(caught.message)
    }
  }

  return (
    <form className="verify" onSubmit={handleSubmit} noValidate>
      <div className="verify__icon" aria-hidden="true">
        <svg viewBox="0 0 24 24" width="30" height="30" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
          <rect x="3" y="5" width="18" height="14" rx="2.5" />
          <path d="M3.5 7l8.5 6 8.5-6" />
        </svg>
      </div>

      <h1 className="verify__title">Verify your email</h1>
      <p className="verify__text">
        {justSent ? "Enter the 6-digit code we sent to" : "Enter the code we emailed to"}
        <br />
        <strong>{email}</strong>
      </p>

      <fieldset className="verify__boxes" onPaste={(event) => {
        event.preventDefault()
        fill(0, event.clipboardData.getData("text"))
      }}>
        <legend className="visually-hidden">6-digit code</legend>
        {digits.map((digit, index) => (
          <input
            key={index}
            id={`${idPrefix}-digit-${index}`}
            ref={(element) => (boxes.current[index] = element)}
            type="text"
            inputMode="numeric"
            autoComplete={index === 0 ? "one-time-code" : "off"}
            aria-label={`Digit ${index + 1}`}
            aria-invalid={error ? "true" : undefined}
            maxLength={2}
            value={digit}
            onChange={(event) => handleChange(index, event)}
            onKeyDown={(event) => handleKeyDown(index, event)}
            onFocus={(event) => event.target.select()}
          />
        ))}
      </fieldset>

      <p className={error ? "verify__message verify__message--error" : "verify__message"} role={error ? "alert" : undefined} aria-live="polite">
        {error || info || "The code expires in 10 minutes."}
      </p>

      <button type="submit" className="btn-primary verify__submit" disabled={busy || code.length !== LENGTH}>
        {busy ? "Checking…" : "Verify & continue"}
      </button>

      <p className="verify__resend">
        Didn't get it?{" "}
        <button type="button" className="link-button" onClick={handleResend} disabled={wait > 0}>
          {wait > 0 ? `Resend in ${wait}s` : "Resend code"}
        </button>
      </p>

      {onBack && (
        <button type="button" className="link-button verify__back" onClick={onBack}>
          ← Use a different email
        </button>
      )}
    </form>
  )
}

export default VerifyEmailForm
