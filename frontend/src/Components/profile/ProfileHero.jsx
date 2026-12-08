import { initials } from "../../utils/initials"
import { FollowButton } from "../SocialButtons"

const ROLE_LABELS = { PARTICIPANT: "Participant", ORGANIZER: "Organizer", ADMIN: "Admin" }

function joined(date) {
  if (!date) return null
  return new Date(date).toLocaleDateString("en-GB", { month: "long", year: "numeric" })
}

/**
 * The top of the profile, like Twitter: banner, round picture, name, bio, favourite categories and stats.
 * `actions` holds the buttons on the right (Edit profile for the owner).
 */
function ProfileHero({ profile, isOwner, actions }) {
  const stats = [
    ["Attended", profile.stats.attended],
    ["Upcoming", profile.stats.upcoming],
    ["Reviews", profile.stats.reviews],
    ["Following", profile.stats.following],
  ]

  return (
    <header className="profile-hero">
      <div
        className="profile-hero__banner"
        style={profile.bannerUrl ? { backgroundImage: `url("${profile.bannerUrl}")` } : undefined}
        role="img"
        aria-label={profile.bannerUrl ? `${profile.name}'s banner` : "Default banner"}
      />

      <div className="profile-hero__row">
        <div className="profile-hero__avatar">
          {profile.avatarUrl ? <img src={profile.avatarUrl} alt="" /> : <span aria-hidden="true">{initials(profile.name)}</span>}
        </div>
        <div className="profile-hero__actions">
          {actions}
          {!isOwner && profile.role === "ORGANIZER" && <FollowButton organizerId={profile.id} />}
        </div>
      </div>

      <div className="profile-hero__info">
        <h1>
          {profile.name}
          {profile.isPrivate && (
            <span className="profile-hero__lock" title="Private profile" aria-label="Private profile">
              🔒
            </span>
          )}
        </h1>
        <p className="profile-hero__meta">
          {ROLE_LABELS[profile.role] ?? profile.role}
          {profile.organizationName && ` · ${profile.organizationName}`}
          {joined(profile.joinedAt) && ` · Joined ${joined(profile.joinedAt)}`}
        </p>

        {profile.hidden ? (
          <p className="profile-hero__private-note">This profile is private.</p>
        ) : (
          <>
            {profile.bio && <p className="profile-hero__bio">{profile.bio}</p>}
            {profile.favoriteCategories.length > 0 && (
              <ul className="profile-chips" aria-label="Favourite categories">
                {profile.favoriteCategories.map((category) => (
                  <li key={category}>{category}</li>
                ))}
              </ul>
            )}
            <dl className="profile-stats">
              {stats.map(([label, value]) => (
                <div key={label}>
                  <dt>{label}</dt>
                  <dd>{value}</dd>
                </div>
              ))}
            </dl>
          </>
        )}
      </div>
    </header>
  )
}

export default ProfileHero
