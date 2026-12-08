import { useEffect, useRef, useState } from "react"
import { getProfile, updateProfile } from "../../services/authService"
import { getCategories } from "../../services/eventService"
import { removeProfilePicture, updateSocialProfile, uploadProfilePicture } from "../../services/socialService"

const BIO_MAX = 160
const MAX_CATEGORIES = 5
const MAX_PICTURE_MB = 5

/**
 * Everything the owner can change: pictures, name, phone, bio, favourite categories and the private switch.
 * onSaved() reloads the profile; onClose() hides the panel.
 */
function EditProfilePanel({ userId, profile, onSaved, onClose }) {
  const [account, setAccount] = useState(null)
  const [values, setValues] = useState({
    name: profile.name ?? "",
    phone: "",
    bio: profile.bio ?? "",
    favoriteCategories: profile.favoriteCategories ?? [],
    isPrivate: profile.isPrivate,
  })
  const [categories, setCategories] = useState([])
  const [error, setError] = useState("")
  const [saving, setSaving] = useState(false)
  const [uploading, setUploading] = useState("")
  const avatarInput = useRef(null)
  const bannerInput = useRef(null)
  const isAdmin = profile.role === "ADMIN"

  useEffect(() => {
    getProfile(userId)
      .then((user) => {
        setAccount(user)
        setValues((current) => ({ ...current, phone: user.phone ?? "" }))
      })
      .catch(() => {})
    getCategories()
      .then((list) => setCategories(list.map((category) => category.name)))
      .catch(() => setCategories([]))
  }, [userId])

  function set(field, value) {
    setValues((current) => ({ ...current, [field]: value }))
    setError("")
  }

  function toggleCategory(name) {
    const chosen = values.favoriteCategories
    if (chosen.includes(name)) set("favoriteCategories", chosen.filter((item) => item !== name))
    else if (chosen.length < MAX_CATEGORIES) set("favoriteCategories", [...chosen, name])
  }

  async function pickPicture(kind, file) {
    if (!file) return
    if (file.size > MAX_PICTURE_MB * 1024 * 1024) {
      setError(`Pictures can be at most ${MAX_PICTURE_MB} MB.`)
      return
    }
    setUploading(kind)
    setError("")
    try {
      await uploadProfilePicture(userId, kind, file)
      await onSaved()
    } catch (err) {
      setError(err.message)
    } finally {
      setUploading("")
    }
  }

  async function removePicture(kind) {
    setUploading(kind)
    try {
      await removeProfilePicture(userId, kind)
      await onSaved()
    } catch (err) {
      setError(err.message)
    } finally {
      setUploading("")
    }
  }

  async function handleSubmit(e) {
    e.preventDefault()
    if (!isAdmin && !values.name.trim()) {
      setError("Please enter your full name.")
      return
    }
    setSaving(true)
    setError("")
    try {
      // Name and phone belong to the account (admins' accounts are fixed); the rest to the social profile.
      if (!isAdmin && account) await updateProfile(userId, { name: values.name, phone: values.phone, email: account.email })
      await updateSocialProfile(userId, values)
      await onSaved()
      onClose()
    } catch (err) {
      setError(err.message)
      setSaving(false)
    }
  }

  return (
    <form className="profile-edit" onSubmit={handleSubmit} noValidate aria-label="Edit profile">
      <div className="profile-edit__head">
        <h2>Edit profile</h2>
        <button type="button" className="btn-secondary" onClick={onClose}>
          Cancel
        </button>
      </div>

      {error && (
        <p className="form-alert" role="alert">
          {error}
        </p>
      )}

      <div className="profile-edit__pictures">
        {[
          ["avatar", "Profile picture", avatarInput, profile.avatarUrl],
          ["banner", "Banner", bannerInput, profile.bannerUrl],
        ].map(([kind, label, input, current]) => (
          <div key={kind} className="profile-edit__picture">
            <span>{label}</span>
            <div className="profile-edit__picture-buttons">
              <button type="button" className="btn-secondary" disabled={Boolean(uploading)} onClick={() => input.current.click()}>
                {uploading === kind ? "Uploading…" : current ? "Change" : "Upload"}
              </button>
              {current && (
                <button type="button" className="btn-secondary" disabled={Boolean(uploading)} onClick={() => removePicture(kind)}>
                  Remove
                </button>
              )}
            </div>
            <input
              ref={input}
              type="file"
              accept="image/png,image/jpeg,image/gif,image/webp"
              hidden
              onChange={(e) => {
                pickPicture(kind, e.target.files[0])
                e.target.value = ""
              }}
            />
          </div>
        ))}
      </div>

      <label htmlFor="edit-name">Full name</label>
      <input
        id="edit-name"
        value={values.name}
        autoComplete="name"
        disabled={isAdmin}
        onChange={(e) => set("name", e.target.value)}
      />

      <label htmlFor="edit-phone">Phone</label>
      <input
        id="edit-phone"
        type="tel"
        placeholder="Optional"
        autoComplete="tel"
        value={values.phone}
        disabled={isAdmin}
        onChange={(e) => set("phone", e.target.value)}
      />
      {isAdmin && <p className="field-hint">Admin accounts are fixed, so the name and phone can&apos;t change.</p>}

      <label htmlFor="edit-bio">Bio</label>
      <textarea
        id="edit-bio"
        rows={3}
        maxLength={BIO_MAX}
        placeholder="Say something about yourself"
        value={values.bio}
        onChange={(e) => set("bio", e.target.value)}
      />
      <p className="field-hint profile-edit__count">
        {values.bio.length}/{BIO_MAX}
      </p>

      <fieldset className="profile-edit__categories">
        <legend>Favourite categories (up to {MAX_CATEGORIES})</legend>
        {categories.map((name) => {
          const on = values.favoriteCategories.includes(name)
          return (
            <button
              key={name}
              type="button"
              className={on ? "chip is-on" : "chip"}
              aria-pressed={on}
              disabled={!on && values.favoriteCategories.length >= MAX_CATEGORIES}
              onClick={() => toggleCategory(name)}
            >
              {name}
            </button>
          )
        })}
      </fieldset>

      <label className="profile-edit__switch">
        <input type="checkbox" checked={values.isPrivate} onChange={(e) => set("isPrivate", e.target.checked)} />
        <span>
          <strong>Private profile</strong>
          <small>Others only see your name and pictures.</small>
        </span>
      </label>

      <div className="account-form__actions">
        <button type="submit" className="btn-primary" disabled={saving}>
          {saving ? "Saving…" : "Save"}
        </button>
      </div>
    </form>
  )
}

export default EditProfilePanel
