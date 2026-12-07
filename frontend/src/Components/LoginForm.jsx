import { useState } from "react"
import { login } from "../services/authService"
import VerifyEmailForm from "./VerifyEmailForm"

// Used by the Login page and by the "sign in to book" dialog on Event Details.
function LoginForm({ onSuccess, idPrefix = "login", onCancel }) {
  const [values, setValues] = useState({ email: "", password: "" })
  const [error, setError] = useState("")
  const [busy, setBusy] = useState(false)
  const [pendingEmail, setPendingEmail] = useState("") // set when the account is not verified yet

  function update(event) {
    setValues((current) => ({ ...current, [event.target.name]: event.target.value }))
    setError("")
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setBusy(true)
    setError("")
    try {
      const session = await login(values.email, values.password)
      onSuccess(session)
    } catch (caught) {
      // The password was right but the email code was never entered: show the code form.
      if (caught.status === 403 && /verify your email/i.test(caught.message)) {
        setPendingEmail(values.email.trim().toLowerCase())
      } else {
        setError(caught.message)
      }
      setBusy(false)
    }
  }

  if (pendingEmail) {
    return (
      <VerifyEmailForm
        email={pendingEmail}
        idPrefix={`${idPrefix}-verify`}
        justSent={false}
        onBack={() => setPendingEmail("")}
        onVerified={onSuccess}
      />
    )
  }

  return (
    <form className="account-form" onSubmit={handleSubmit} noValidate>
      {error && (
        <p className="form-alert" role="alert">
          {error}
        </p>
      )}

      <label htmlFor={`${idPrefix}-email`}>Email</label>
      <input
        id={`${idPrefix}-email`}
        name="email"
        type="email"
        autoComplete="email"
        value={values.email}
        onChange={update}
        required
      />

      <label htmlFor={`${idPrefix}-password`}>Password</label>
      <input
        id={`${idPrefix}-password`}
        name="password"
        type="password"
        autoComplete="current-password"
        value={values.password}
        onChange={update}
        required
      />

      <div className="account-form__actions">
        {onCancel && (
          <button type="button" className="btn-secondary" onClick={onCancel}>
            Cancel
          </button>
        )}
        <button type="submit" className="btn-primary" disabled={busy || !values.email || !values.password}>
          {busy ? "Signing in…" : "Log in"}
        </button>
      </div>
    </form>
  )
}

export default LoginForm
