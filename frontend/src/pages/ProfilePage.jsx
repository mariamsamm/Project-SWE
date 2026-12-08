import { useEffect, useState } from "react"
import { useSession } from "../hooks/useSession"
import { getProfile, updateProfile } from "../services/authService"
import { formatShortDate } from "../utils/format"
import { currentPathWithSearch, goTo, pageUrl } from "../utils/navigation"
import "./AccountPages.css"
import "./ProfilePage.css"

const ROLE_LABELS = { PARTICIPANT: "Participant", ORGANIZER: "Organizer", ADMIN: "Admin" }

/**
 * ?page=profile — see your account and change your name and phone.
 * The email can't be changed (it is verified) and admin accounts are fixed, as the backend decides.
 */
function ProfilePage() {
  const session = useSession()
  const [profile, setProfile] = useState(null)
  const [values, setValues] = useState({ name: "", phone: "" })
  const [status, setStatus] = useState("loading")
  const [error, setError] = useState("")
  const [saved, setSaved] = useState(false)
  const [saving, setSaving] = useState(false)
  const userId = session?.id

  useEffect(() => {
    if (!userId) {
      goTo(pageUrl("login", { next: currentPathWithSearch() }))
      return
    }
    let active = true
    getProfile(userId)
      .then((user) => {
        if (!active) return
        setProfile(user)
        setValues({ name: user.name ?? "", phone: user.phone ?? "" })
        setStatus("ready")
      })
      .catch(() => active && setStatus("error"))
    return () => {
      active = false
    }
  }, [userId])

  function update(e) {
    setValues((current) => ({ ...current, [e.target.name]: e.target.value }))
    setSaved(false)
    setError("")
  }

  async function handleSubmit(e) {
    e.preventDefault()
    if (!values.name.trim()) {
      setError("Please enter your full name.")
      return
    }
    setSaving(true)
    setError("")
    try {
      const user = await updateProfile(userId, { ...values, email: profile.email })
      setProfile(user)
      setValues({ name: user.name ?? "", phone: user.phone ?? "" })
      setSaved(true)
    } catch (err) {
      setError(err.message)
    } finally {
      setSaving(false)
    }
  }

  if (!userId) return <main className="account-page"><p role="status">Redirecting to log in…</p></main>
  if (status === "loading") return <main className="account-page"><p role="status">Loading your profile…</p></main>
  if (status === "error") {
    return (
      <main className="account-page">
        <p role="alert">We couldn&apos;t load your profile. Please refresh.</p>
      </main>
    )
  }

  const isAdmin = profile.role === "ADMIN"
  const changed = values.name.trim() !== (profile.name ?? "") || values.phone.trim() !== (profile.phone ?? "")

  return (
    <main className="account-page profile-page">
      <div className="profile-page__head">
        <span className="profile-page__avatar" aria-hidden="true">
          {initials(profile.name)}
        </span>
        <div>
          <h1>{profile.name}</h1>
          <p className="account-page__intro">
            {ROLE_LABELS[profile.role] ?? profile.role}
            {profile.organizationName && ` · ${profile.organizationName}`}
          </p>
        </div>
      </div>

      <form className="account-form" onSubmit={handleSubmit} noValidate>
        {saved && (
          <p className="profile-page__saved" role="status">
            ✓ Your profile was saved.
          </p>
        )}
        {error && (
          <p className="form-alert" role="alert">
            {error}
          </p>
        )}

        <label htmlFor="profile-name">Full name</label>
        <input
          id="profile-name"
          name="name"
          autoComplete="name"
          value={values.name}
          onChange={update}
          disabled={isAdmin}
          aria-invalid={error && !values.name.trim() ? "true" : undefined}
        />

        <label htmlFor="profile-email">Email</label>
        <input id="profile-email" type="email" value={profile.email} disabled aria-describedby="profile-email-hint" />
        <p className="field-hint" id="profile-email-hint">Your email is verified, so it can&apos;t be changed.</p>

        <label htmlFor="profile-phone">Phone</label>
        <input
          id="profile-phone"
          name="phone"
          type="tel"
          autoComplete="tel"
          placeholder="Optional"
          value={values.phone}
          onChange={update}
          disabled={isAdmin}
        />

        {profile.dateOfBirth && (
          <>
            <label htmlFor="profile-dob">Date of birth</label>
            <input id="profile-dob" value={formatShortDate(profile.dateOfBirth)} disabled />
          </>
        )}

        {isAdmin ? (
          <p className="field-hint">Admin accounts are fixed and can&apos;t be changed.</p>
        ) : (
          <div className="account-form__actions">
            <button type="submit" className="btn-primary" disabled={saving || !changed}>
              {saving ? "Saving…" : "Save changes"}
            </button>
          </div>
        )}
      </form>
    </main>
  )
}

/** "Mariam Samir Zeinhom" -> "MZ" */
function initials(name) {
  const parts = String(name ?? "").trim().split(/\s+/).filter(Boolean)
  if (parts.length === 0) return "?"
  return (parts[0][0] + (parts.length > 1 ? parts[parts.length - 1][0] : "")).toUpperCase()
}

export default ProfilePage
