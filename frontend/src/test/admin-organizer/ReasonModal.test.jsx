// COMPONENT TEST - the "write a reason" dialog used to reject or unpublish (ReasonModal.jsx),
// used the way an admin or organizer would: typing, clicking quick reasons, confirming.
import { render, screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it, vi } from "vitest"
import ReasonModal from "../../Components/ReasonModal"

function open(props = {}) {
  const onConfirm = vi.fn()
  const onCancel = vi.fn()
  render(
    <ReasonModal
      title="Reject event"
      message="Tell the organizer why."
      confirmLabel="Reject"
      onConfirm={onConfirm}
      onCancel={onCancel}
      {...props}
    />
  )
  return { onConfirm, onCancel, user: userEvent.setup() }
}

describe("ReasonModal", () => {
  it("shows the title and message", () => {
    open()
    expect(screen.getByRole("heading", { name: "Reject event" })).toBeInTheDocument()
    expect(screen.getByText("Tell the organizer why.")).toBeInTheDocument()
    expect(screen.getByText("(optional)")).toBeInTheDocument()
  })

  it("blocks a reason that is too short and shows an error", async () => {
    const { onConfirm, user } = open({ minLength: 10 })

    await user.type(screen.getByRole("textbox"), "Too short")
    await user.click(screen.getByRole("button", { name: "Reject" }))

    expect(onConfirm).not.toHaveBeenCalled()
    expect(screen.getByRole("alert")).toHaveTextContent("at least 10 characters")
  })

  it("sends the trimmed reason when it is long enough", async () => {
    const { onConfirm, user } = open({ minLength: 10 })

    await user.type(screen.getByRole("textbox"), "  Missing venue photos  ")
    await user.click(screen.getByRole("button", { name: "Reject" }))

    expect(onConfirm).toHaveBeenCalledWith("Missing venue photos")
  })

  it("a quick reason chip fills the text box", async () => {
    const { onConfirm, user } = open({ suggestions: ["Wrong date", "Duplicate event"] })

    await user.click(screen.getByRole("button", { name: "Duplicate event" }))
    expect(screen.getByRole("textbox")).toHaveValue("Duplicate event")

    await user.click(screen.getByRole("button", { name: "Reject" }))
    expect(onConfirm).toHaveBeenCalledWith("Duplicate event")
  })

  it("Back calls onCancel", async () => {
    const { onCancel, user } = open()
    await user.click(screen.getByRole("button", { name: "Back" }))
    expect(onCancel).toHaveBeenCalled()
  })

  it("shows 'Working…' and disables the buttons while busy", () => {
    open({ busy: true })
    expect(screen.getByRole("button", { name: "Working…" })).toBeDisabled()
    expect(screen.getByRole("button", { name: "Back" })).toBeDisabled()
  })
})
