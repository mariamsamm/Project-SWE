import { DEMO_ACCOUNT, DEMO_ADMIN, DEMO_ORGANIZER, DEMO_USHER } from "../services/authService"
import LoginForm from "../Components/LoginForm"
import { goTo, pageUrl, safeNext } from "../utils/navigation"
import "./AccountPages.css"

function LoginPage() {
  const next = safeNext(new URLSearchParams(window.location.search).get("next"), "/")

  return (
    <main className="account-page">
      <h1>Log in</h1>
      <p className="account-page__intro">Log in to book tickets and see your registrations.</p>

      <LoginForm
        onSuccess={(session) => {
          // Admins always open the admin dashboard straight away (unless they were
          // heading to another admin page). Organizers with nowhere special to go land
          // on their dashboard; everyone else goes back to where they were.
          const adminPage = /[?&]page=(admin|review-event)/.test(next)
          if (session.role === "ADMIN") return goTo(adminPage ? next : pageUrl("admin"))
          // Ushers only work at the door: always open their dashboard.
          if (session.role === "USHER") return goTo(pageUrl("usher"))
          goTo(session.role === "ORGANIZER" && next === "/" ? pageUrl("organizer") : next)
        }}
      />

      <p className="account-page__switch">
        New to EventHub? <a href={pageUrl("signup", next !== "/" ? { next } : {})}>Create an account</a>
      </p>

      <aside className="demo-hint" aria-label="Demo accounts">
        <strong>Demo participant</strong>
        <span>{DEMO_ACCOUNT.email}</span>
        <span>{DEMO_ACCOUNT.password}</span>
        <strong>Demo organizer</strong>
        <span>{DEMO_ORGANIZER.email}</span>
        <span>{DEMO_ORGANIZER.password}</span>
        <strong>Demo admin</strong>
        <span>{DEMO_ADMIN.email}</span>
        <span>{DEMO_ADMIN.password}</span>
        <strong>Demo usher</strong>
        <span>{DEMO_USHER.email}</span>
        <span>{DEMO_USHER.password}</span>
        <small>Test accounts for trying out each role.</small>
      </aside>
    </main>
  )
}

export default LoginPage
