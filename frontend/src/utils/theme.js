// Light / dark mode. The choice is saved in the browser (localStorage)
// and put on <html data-theme="..."> so the CSS can switch colors.
const KEY = "eventhub.theme"

export function getTheme() {
  try {
    return localStorage.getItem(KEY) === "light" ? "light" : "dark"
  } catch {
    return "dark"
  }
}

export function setTheme(theme) {
  const apply = () => {
    document.documentElement.dataset.theme = theme
    try {
      localStorage.setItem(KEY, theme)
    } catch {
      // Private browsing: the choice just isn't remembered.
    }
  }

  // Fade smoothly between the two looks where the browser supports it.
  const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches
  if (document.startViewTransition && !reduceMotion) document.startViewTransition(apply)
  else apply()
}
