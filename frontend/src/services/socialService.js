import { api, imageUrl } from "./api"

// The Twitter-style profile, "Interested" events and following organizers.
// See the-Final-backend/src/main/java/com/eventsapp/profile/controller/SocialProfileController.java

/** A profile as `viewerId` sees it. Private profiles come back with hidden: true for other people. */
export async function getPublicProfile(userId, viewerId) {
  const query = viewerId ? `?viewerId=${viewerId}` : ""
  const profile = await api(`/api/public/users/${userId}${query}`)
  return {
    ...profile,
    avatarUrl: imageUrl(profile.avatarPath),
    bannerUrl: imageUrl(profile.bannerPath),
    attended: profile.attended.map((event) => ({ ...event, imageUrl: imageUrl(event.imagePath) })),
    interested: profile.interested.map((event) => ({ ...event, imageUrl: imageUrl(event.imagePath) })),
  }
}

/** Saves the bio, favourite categories and private switch. */
export function updateSocialProfile(userId, { bio, favoriteCategories, isPrivate }) {
  return api(`/api/users/${userId}/social`, {
    method: "PUT",
    body: { bio: bio?.trim() || null, favoriteCategories, isPrivate: Boolean(isPrivate) },
  })
}

/** kind is "avatar" (profile picture) or "banner". Returns the new picture's URL. */
export async function uploadProfilePicture(userId, kind, file) {
  const form = new FormData()
  form.append("file", file)
  const { path } = await api(`/api/users/${userId}/${kind}`, { method: "POST", form })
  return imageUrl(path)
}

export function removeProfilePicture(userId, kind) {
  return api(`/api/users/${userId}/${kind}`, { method: "DELETE" })
}

/* ---------- Interested ---------- */

export function getInterests(userId) {
  return api(`/api/users/${userId}/interests`)
}

export function setInterested(userId, eventId, interested) {
  return api(`/api/users/${userId}/interests/${eventId}`, { method: interested ? "POST" : "DELETE" })
}

/* ---------- Follow ---------- */

export function getFollows(userId) {
  return api(`/api/users/${userId}/follows`)
}

export function setFollowing(userId, organizerId, following) {
  return api(`/api/users/${userId}/follows/${organizerId}`, { method: following ? "POST" : "DELETE" })
}

export async function getFollowerCount(organizerId) {
  const { followers } = await api(`/api/public/organizers/${organizerId}/followers`)
  return followers
}
