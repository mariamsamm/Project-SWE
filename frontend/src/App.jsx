import Footer from "./Components/Footer"
import Navbar from "./Components/Navbar"
import HomePage from "./pages/HomePage"
import EventDetailsPage from "./pages/EventDetailsPage"
import LoginPage from "./pages/LoginPage"
import SignupPage from "./pages/SignupPage"
import MyRegistrationsPage from "./pages/MyRegistrationsPage"
import MyTicketPage from "./pages/MyTicketPage"
import OrganizerDashboard from "./pages/OrganizerDashboard"
import CreateEventPage from "./pages/CreateEventPage"
import ManageEventPage from "./pages/ManageEventPage"
import AdminDashboard from "./pages/AdminDashboard"
import AdminEventsPage from "./pages/AdminEventsPage"
import AdminUsersPage from "./pages/AdminUsersPage"
import AdminReviewsPage from "./pages/AdminReviewsPage"
import ReviewEventPage from "./pages/ReviewEventPage"
import CheckInPage from "./pages/CheckInPage"
import FeedbackPage from "./pages/FeedbackPage"
import MyFeedbackPage from "./pages/MyFeedbackPage"
import AdminFeedbackPage from "./pages/AdminFeedbackPage"
import MyHistoryPage from "./pages/MyHistoryPage"
import AdminHistoryPage from "./pages/AdminHistoryPage"
import WebsiteFeedbackPage from "./pages/WebsiteFeedbackPage"
import TicketCheckPage from "./pages/TicketCheckPage"
import ProfilePage from "./pages/ProfilePage"
import UsherDashboard from "./pages/UsherDashboard"
import UsherEventPage from "./pages/UsherEventPage"
import AdminUshersPage from "./pages/AdminUshersPage"
import OrganizerPublicPage from "./pages/OrganizerPublicPage"
import { useEffect, useRef } from "react"

function AccountDialog({ children, onClose, title }) {
  const dialogRef = useRef(null)

  useEffect(() => {
    const dialog = dialogRef.current
    if (!dialog.open) dialog.showModal()

    return () => {
      if (dialog.open) dialog.close()
    }
  }, [])

  return (
    <dialog
      ref={dialogRef}
      className="account-dialog"
      aria-label={title}
      onCancel={(event) => {
        event.preventDefault()
        onClose()
      }}
    >
      <button type="button" className="dialog-close" aria-label="Close" onClick={onClose}>
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M6 6l12 12M18 6 6 18" />
        </svg>
      </button>
      {children}
    </dialog>
  )
}

function App() {
  const params = new URLSearchParams(window.location.search)
  const eventId = params.get("event")
  const page = params.get("page")
  // Dashboards have their own side menu, so they get no footer.
  const isStaffPage =
    page?.startsWith("admin") || ["organizer", "create-event", "manage-event", "check-in", "review-event", "usher", "usher-event"].includes(page)

  let content
  if (page === "login" || page === "signup") {
  const isSignup = page === "signup"

  content = (
    <>
      <HomePage />
      <AccountDialog
        title={isSignup ? "Create your account" : "Log in"}
        onClose={() => window.location.assign("/")}
      >
        {isSignup ? <SignupPage /> : <LoginPage />}
      </AccountDialog>
    </>
  )
}

  else if (page === "organizer") content = <OrganizerDashboard />
  else if (page === "create-event") content = <CreateEventPage eventId={params.get("id")} />
  else if (page === "manage-event") content = <ManageEventPage eventId={params.get("id")} />
  else if (page === "admin") content = <AdminDashboard />
  else if (page === "admin-events") content = <AdminEventsPage />
  else if (page === "admin-users") content = <AdminUsersPage />
  else if (page === "admin-reviews") content = <AdminReviewsPage />
  else if (page === "admin-feedback") content = <AdminFeedbackPage />
  else if (page === "feedback") content = <FeedbackPage eventId={params.get("id")} editId={params.get("edit")} />
  else if (page === "profile") content = <ProfilePage />
  else if (page === "user") content = <ProfilePage key={params.get("id")} userId={params.get("id")} />
  else if (page === "organizer-profile") content = <OrganizerPublicPage organizerId={params.get("id")} />
  else if (page === "ticket-check") content = <TicketCheckPage code={params.get("code")} />
  else if (page === "website-feedback") content = <WebsiteFeedbackPage editId={params.get("edit")} />
  else if (page === "my-feedback") content = <MyFeedbackPage saved={params.get("saved")} />
  else if (page === "history") content = <MyHistoryPage />
  else if (page === "admin-history") content = <AdminHistoryPage userId={params.get("user")} />
  else if (page === "admin-ushers") content = <AdminUshersPage />
  else if (page === "check-in") content = <CheckInPage eventId={params.get("id")} />
  else if (page === "usher") content = <UsherDashboard />
  else if (page === "usher-event") content = <UsherEventPage eventId={params.get("id")} />
  else if (page === "review-event") content = <ReviewEventPage eventId={params.get("id")} />
  else if (page === "registrations") content = <MyRegistrationsPage />
  else if (page === "ticket") content = <MyTicketPage registrationId={params.get("id") ?? ""} />
  else if (eventId !== null) content = <EventDetailsPage eventId={eventId} />
  else content = <HomePage />

  return (
    <>
      <Navbar />
      {(page || eventId !== null) && (
  <div className="page-back">
    <button
      type="button"
      onClick={() => {
        if (window.history.length > 1) {
          window.history.back()
        } else {
          window.location.assign("/")
        }
      }}
    >
      ← Back
    </button>
  </div>
)}

      {content}
      {!isStaffPage && <Footer />}
    </>
  )
}

export default App
