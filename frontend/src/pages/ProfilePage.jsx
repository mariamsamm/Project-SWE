import { useCallback, useEffect, useState } from "react"
import BadgeGrid from "../Components/profile/BadgeGrid"
import EditProfilePanel from "../Components/profile/EditProfilePanel"
import EventTiles from "../Components/profile/EventTiles"
import ProfileHero from "../Components/profile/ProfileHero"
import { useSession } from "../hooks/useSession"
import { listMyRegistrations } from "../services/registrationService"
import { getPublicProfile } from "../services/socialService"
import { initials } from "../utils/initials"
import { currentPathWithSearch, goTo, pageUrl } from "../utils/navigation"
import "./AccountPages.css"
import "./ProfilePage.css"

/** Bookings that are still to come, newest event first. Only the owner sees these (they lead to ticket codes). */
function upcomingTickets(registrations) {
  const now = Date.now()
  return registrations
    .filter((r) => (r.status === "CONFIRMED" || r.status === "PENDING") && r.event?.startDate)
    .filter((r) => new Date(r.event.startDate).getTime() > now)
    .sort((a, b) => new Date(a.event.startDate) - new Date(b.event.startDate))
    .map((r) => ({
      key: r.id,
      eventId: r.eventId,
      eventName: r.event.title ?? r.eventName,
      imageUrl: r.event.imageUrl,
      category: r.event.category,
      date: r.event.startDate,
      label: r.status === "PENDING" ? "Waiting for approval" : undefined,
      href: pageUrl("ticket", { id: r.id }),
    }))
}

/**
 * A Twitter-style profile.
 *   ?page=profile         my own profile (can edit, sees upcoming tickets)
 *   ?page=user&id=ID      someone else's profile (private ones show only the top)
 */
function ProfilePage({ userId: requestedId }) {
  const session = useSession()
  const viewerId = session?.id ?? null
  const userId = requestedId ? Number(requestedId) : viewerId
  const isOwner = Boolean(viewerId) && Number(userId) === Number(viewerId)

  const [profile, setProfile] = useState(null)
  const [upcoming, setUpcoming] = useState([])
  const [status, setStatus] = useState("loading")
  const [tab, setTab] = useState("attended")
  const [editing, setEditing] = useState(false)

  /** Profile + (for the owner) upcoming tickets. */
  const fetchAll = useCallback(
    () =>
      Promise.all([
        getPublicProfile(userId, viewerId),
        isOwner ? listMyRegistrations(userId).catch(() => []) : [],
      ]),
    [userId, viewerId, isOwner],
  )

  /** Called by the edit panel after a save, so the page shows the new data. */
  const reload = useCallback(async () => {
    const [data, registrations] = await fetchAll()
    setProfile(data)
    setUpcoming(upcomingTickets(registrations))
  }, [fetchAll])

  useEffect(() => {
    if (!userId) {
      goTo(pageUrl("login", { next: currentPathWithSearch() }))
      return
    }
    let active = true
    fetchAll()
      .then(([data, registrations]) => {
        if (!active) return
        setProfile(data)
        setUpcoming(upcomingTickets(registrations))
        setStatus("ready")
      })
      .catch(() => active && setStatus("error"))
    return () => {
      active = false
    }
  }, [userId, fetchAll])

  if (!userId) return <main className="account-page"><p role="status">Redirecting to log in…</p></main>
  if (status === "loading") return <main className="profile-page"><p role="status">Loading profile…</p></main>
  if (status === "error") {
    return (
      <main className="account-page">
        <p role="alert">We couldn&apos;t load this profile.</p>
      </main>
    )
  }

  const tabs = [
    { id: "attended", label: "Attended", count: profile.attended.length },
    ...(isOwner ? [{ id: "upcoming", label: "Upcoming", count: upcoming.length }] : []),
    { id: "interested", label: "Interested", count: profile.interested.length },
    { id: "badges", label: "Badges", count: profile.badges.filter((badge) => badge.earned).length },
    { id: "following", label: "Following", count: profile.following.length },
  ]

  return (
    <main className="profile-page">
      <ProfileHero
        profile={profile}
        isOwner={isOwner}
        actions={
          isOwner && !editing ? (
            <button type="button" className="btn-secondary" onClick={() => setEditing(true)}>
              Edit profile
            </button>
          ) : null
        }
      />

      {editing && (
        <EditProfilePanel userId={userId} profile={profile} onSaved={reload} onClose={() => setEditing(false)} />
      )}

      {!profile.hidden && (
        <>
          <div className="profile-tabs" role="tablist" aria-label="Profile sections">
            {tabs.map((item) => (
              <button
                key={item.id}
                type="button"
                role="tab"
                id={`tab-${item.id}`}
                aria-selected={tab === item.id}
                aria-controls={`panel-${item.id}`}
                className={tab === item.id ? "profile-tabs__tab is-active" : "profile-tabs__tab"}
                onClick={() => setTab(item.id)}
              >
                {item.label}
                <span className="profile-tabs__count">{item.count}</span>
              </button>
            ))}
          </div>

          <section className="profile-panel" role="tabpanel" id={`panel-${tab}`} aria-labelledby={`tab-${tab}`}>
            {tab === "attended" && (
              <EventTiles
                variant="stamp"
                items={profile.attended}
                empty={
                  isOwner
                    ? "Your stamps show up here after your ticket is scanned at an event."
                    : "No events attended yet."
                }
              />
            )}
            {tab === "upcoming" && (
              <EventTiles items={upcoming} empty="No upcoming tickets. Find an event on the home page!" />
            )}
            {tab === "interested" && (
              <EventTiles
                items={profile.interested}
                empty={isOwner ? "Tap ☆ Interested on an event to save it here." : "Nothing saved yet."}
              />
            )}
            {tab === "badges" && <BadgeGrid badges={profile.badges} />}
            {tab === "following" &&
              (profile.following.length === 0 ? (
                <p className="profile-section__note">
                  {isOwner ? "Follow organizers from their events to hear about new ones." : "Not following anyone yet."}
                </p>
              ) : (
                <ul className="following-list">
                  {profile.following.map((organizer) => (
                    <li key={organizer.organizerId}>
                      <a href={pageUrl("user", { id: organizer.organizerId })}>
                        <span className="following-list__avatar" aria-hidden="true">
                          {initials(organizer.organizationName || organizer.name)}
                        </span>
                        <span>
                          <strong>{organizer.organizationName || organizer.name}</strong>
                          {organizer.organizationName && <small>{organizer.name}</small>}
                        </span>
                      </a>
                    </li>
                  ))}
                </ul>
              ))}
          </section>
        </>
      )}
    </main>
  )
}

export default ProfilePage
