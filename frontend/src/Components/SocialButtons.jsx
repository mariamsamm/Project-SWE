import { useEffect, useState } from "react"
import { useSession } from "../hooks/useSession"
import { getFollowerCount, getFollows, getInterests, setFollowing, setInterested } from "../services/socialService"
import { currentPathWithSearch, goTo, pageUrl } from "../utils/navigation"
import "./SocialButtons.css"

function goToLogin() {
  goTo(pageUrl("login", { next: currentPathWithSearch() }))
}

/** "☆ Interested" / "★ Interested" on an event. The event then shows on the user's profile. */
export function InterestButton({ eventId }) {
  const session = useSession()
  const userId = session?.id
  const [on, setOn] = useState(false)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (!userId) return
    let active = true
    getInterests(userId)
      .then((ids) => active && setOn(ids.includes(Number(eventId))))
      .catch(() => {})
    return () => {
      active = false
    }
  }, [userId, eventId])

  async function toggle() {
    if (!userId) return goToLogin()
    setBusy(true)
    try {
      const ids = await setInterested(userId, eventId, !on)
      setOn(ids.includes(Number(eventId)))
    } finally {
      setBusy(false)
    }
  }

  return (
    <button
      type="button"
      className={on ? "social-btn social-btn--interest is-on" : "social-btn social-btn--interest"}
      aria-pressed={on}
      disabled={busy}
      onClick={toggle}
    >
      <span aria-hidden="true">{on ? "★" : "☆"}</span> Interested
    </button>
  )
}

/** "Follow" / "Following" for an organizer, with their follower count. */
export function FollowButton({ organizerId }) {
  const session = useSession()
  const userId = session?.id
  const [on, setOn] = useState(false)
  const [followers, setFollowers] = useState(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    let active = true
    getFollowerCount(organizerId)
      .then((n) => active && setFollowers(n))
      .catch(() => {})
    if (userId) {
      getFollows(userId)
        .then((ids) => active && setOn(ids.includes(Number(organizerId))))
        .catch(() => {})
    }
    return () => {
      active = false
    }
  }, [userId, organizerId])

  // Organizers can't follow themselves.
  if (userId && Number(userId) === Number(organizerId)) return null

  async function toggle() {
    if (!userId) return goToLogin()
    setBusy(true)
    try {
      const ids = await setFollowing(userId, organizerId, !on)
      const now = ids.includes(Number(organizerId))
      setFollowers((n) => (n == null ? n : n + (now === on ? 0 : now ? 1 : -1)))
      setOn(now)
    } finally {
      setBusy(false)
    }
  }

  return (
    <button
      type="button"
      className={on ? "social-btn social-btn--follow is-on" : "social-btn social-btn--follow"}
      aria-pressed={on}
      disabled={busy}
      onClick={toggle}
    >
      {on ? "Following" : "Follow"}
      {followers != null && <span className="social-btn__count">{followers}</span>}
    </button>
  )
}
