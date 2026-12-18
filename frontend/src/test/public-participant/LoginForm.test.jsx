// COMPONENT TEST - the login form (LoginForm.jsx), used the way a visitor would.
import { render, screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it, vi } from "vitest"
import LoginForm from "../../Components/LoginForm"
import { mockBackend } from "../helpers"

function renderForm(props = {}) {
  const onSuccess = vi.fn()
  render(<LoginForm onSuccess={onSuccess} {...props} />)
  return { onSuccess, user: userEvent.setup() }
}

describe("LoginForm", () => {
  it("the Log in button stays disabled until both fields are filled", async () => {
    const { user } = renderForm()
    const button = screen.getByRole("button", { name: "Log in" })

    expect(button).toBeDisabled()
    await user.type(screen.getByLabelText("Email"), "layla@eventhub.com")
    expect(button).toBeDisabled()
    await user.type(screen.getByLabelText("Password"), "EventHub#2026")
    expect(button).toBeEnabled()
  })

  it("logs in and hands the session to the page", async () => {
    mockBackend({ id: 20, fullName: "Layla Shaheen", email: "layla@eventhub.com", role: "ORGANIZER" })
    const { onSuccess, user } = renderForm()

    await user.type(screen.getByLabelText("Email"), "layla@eventhub.com")
    await user.type(screen.getByLabelText("Password"), "EventHub#2026")
    await user.click(screen.getByRole("button", { name: "Log in" }))

    expect(onSuccess).toHaveBeenCalledWith(expect.objectContaining({ id: 20, role: "ORGANIZER" }))
  })

  it("shows the error from the backend and lets the user try again", async () => {
    mockBackend({ message: "Invalid email or password." }, 401)
    const { onSuccess, user } = renderForm()

    await user.type(screen.getByLabelText("Email"), "layla@eventhub.com")
    await user.type(screen.getByLabelText("Password"), "wrong")
    await user.click(screen.getByRole("button", { name: "Log in" }))

    expect(await screen.findByRole("alert")).toHaveTextContent("Invalid email or password.")
    expect(onSuccess).not.toHaveBeenCalled()
    expect(screen.getByRole("button", { name: "Log in" })).toBeEnabled()
  })

  it("typing again hides the old error", async () => {
    mockBackend({ message: "Invalid email or password." }, 401)
    const { user } = renderForm()

    await user.type(screen.getByLabelText("Email"), "layla@eventhub.com")
    await user.type(screen.getByLabelText("Password"), "wrong")
    await user.click(screen.getByRole("button", { name: "Log in" }))
    await screen.findByRole("alert")

    await user.type(screen.getByLabelText("Password"), "1")
    expect(screen.queryByRole("alert")).not.toBeInTheDocument()
  })

  it("shows a Cancel button only when the page gives onCancel", async () => {
    const onCancel = vi.fn()
    const { user } = renderForm({ onCancel })

    await user.click(screen.getByRole("button", { name: "Cancel" }))
    expect(onCancel).toHaveBeenCalled()
  })

  it("has no Cancel button on the normal login page", () => {
    renderForm()
    expect(screen.queryByRole("button", { name: "Cancel" })).not.toBeInTheDocument()
  })
})
