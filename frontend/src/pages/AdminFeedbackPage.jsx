import FeedbackSummary from "../Components/FeedbackSummary"
import StaffLayout, { StaffHeader } from "../Components/StaffLayout"
import "./OrganizerPages.css"
import "./StaffPages.css"

/** ?page=admin-feedback — average ratings for the whole platform and the website feedback. */
function AdminFeedbackPage() {
  return (
    <StaffLayout roles={["ADMIN"]} active="feedback">
      <StaffHeader eyebrow="Admin" title="Feedback">
        <p className="organizer-muted staff-header-note">
          What participants think of the events, the organizers and the website.
        </p>
      </StaffHeader>

      <section className="organizer-panel" aria-label="Feedback">
        <FeedbackSummary />
      </section>
    </StaffLayout>
  )
}

export default AdminFeedbackPage
