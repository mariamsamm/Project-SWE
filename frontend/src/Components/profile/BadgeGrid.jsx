// One emoji per badge id from the backend (SocialProfileService.badges).
const ICONS = {
  "first-event": "🎟️",
  regular: "🔥",
  "music-lover": "🎵",
  explorer: "🧭",
  "early-bird": "🐦",
  reviewer: "⭐",
}

/** Every badge: earned ones in colour, the rest locked with what it takes to get them. */
function BadgeGrid({ badges }) {
  const earned = badges.filter((badge) => badge.earned).length

  return (
    <section aria-label="Badges">
      <p className="profile-section__note">
        {earned} of {badges.length} badges earned
      </p>
      <ul className="badge-grid">
        {badges.map((badge) => (
          <li key={badge.id} className={badge.earned ? "badge is-earned" : "badge"}>
            <span className="badge__icon" aria-hidden="true">
              {badge.earned ? ICONS[badge.id] ?? "🏅" : "🔒"}
            </span>
            <strong>{badge.label}</strong>
            <span className="badge__how">{badge.earned ? "Earned" : badge.description}</span>
          </li>
        ))}
      </ul>
    </section>
  )
}

export default BadgeGrid
