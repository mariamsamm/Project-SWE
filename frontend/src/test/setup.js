// Runs before every frontend test file.
import "@testing-library/jest-dom/vitest"
import { cleanup } from "@testing-library/react"
import { afterEach, vi } from "vitest"

// jsdom has no real <dialog>: give it the two methods our modals call.
if (typeof HTMLDialogElement !== "undefined") {
  HTMLDialogElement.prototype.showModal ??= function showModal() { this.open = true }
  HTMLDialogElement.prototype.close ??= function close() { this.open = false }
}

afterEach(() => {
  cleanup()               // remove rendered components
  sessionStorage.clear()  // log out between tests
  localStorage.clear()
  vi.restoreAllMocks()    // undo fetch mocks
  vi.unstubAllGlobals()
})
