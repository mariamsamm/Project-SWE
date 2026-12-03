import { useState } from "react"
import { getTheme, setTheme } from "../utils/theme"
import "./ThemeToggle.css"

/** Sun / moon button in the navbar: switches light and dark mode. */
function ThemeToggle() {
  const [theme, setThemeState] = useState(getTheme)
  const isLight = theme === "light"

  function toggle() {
    const next = isLight ? "dark" : "light"
    setTheme(next)
    setThemeState(next)
  }

  return (
    <button
      type="button"
      className={isLight ? "theme-toggle is-light" : "theme-toggle"}
      aria-label={isLight ? "Switch to dark mode" : "Switch to light mode"}
      title={isLight ? "Dark mode" : "Light mode"}
      onClick={toggle}
    >
      {/* Sun: shown in dark mode (click it for light) */}
      <svg className="theme-toggle__sun" viewBox="0 0 24 24" aria-hidden="true">
        <circle cx="12" cy="12" r="4.5" />
        <path d="M12 2v2.5M12 19.5V22M2 12h2.5M19.5 12H22M4.9 4.9l1.8 1.8M17.3 17.3l1.8 1.8M4.9 19.1l1.8-1.8M17.3 6.7l1.8-1.8" />
      </svg>
      {/* Moon: shown in light mode (click it for dark) */}
      <svg className="theme-toggle__moon" viewBox="0 0 24 24" aria-hidden="true">
        <path d="M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z" />
      </svg>
    </button>
  )
}

export default ThemeToggle
