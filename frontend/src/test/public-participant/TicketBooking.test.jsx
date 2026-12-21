// COMPONENT TEST - the "Select tickets" box on the event page (TicketBooking.jsx),
// used the way a visitor would: pressing + and -, then "Book now". The backend is faked.
import { render, screen, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it } from "vitest"
import TicketBooking from "../../Components/TicketBooking"
import { loginAs, mockBackend } from "../helpers"

const DAY = 24 * 60 * 60 * 1000

function makeEvent(categories) {
  return { id: 1, title: "Cairo Jazz Night", ticketCategories: categories }
}

const general = { id: 11, name: "General", price: 150, available: 20 }
const vip = { id: 12, name: "VIP", price: 400, available: 5, maxPerOrder: 2 }

function open(categories = [general, vip]) {
  render(<TicketBooking event={makeEvent(categories)} />)
  return userEvent.setup()
}

const add = (name) => screen.getByRole("button", { name: `Add one ${name} ticket` })
const remove = (name) => screen.getByRole("button", { name: `Remove one ${name} ticket` })
const quantity = (name) => screen.getByLabelText(`${name} quantity`)

describe("TicketBooking", () => {
  it("shows every ticket type with how many are left, and hides paused ones", () => {
    open([general, vip, { id: 13, name: "Backstage", price: 900, available: 3, paused: true }])

    expect(screen.getByText("General")).toBeInTheDocument()
    expect(screen.getByText(/20 left/)).toBeInTheDocument()
    expect(screen.getByText("Max 2 per order")).toBeInTheDocument()
    expect(screen.queryByText("Backstage")).not.toBeInTheDocument()
  })

  it("+ and - change the quantity and the total; - is disabled at 0", async () => {
    const user = open()
    expect(remove("General")).toBeDisabled()

    await user.click(add("General"))
    await user.click(add("General"))
    expect(quantity("General")).toHaveTextContent("2")
    expect(screen.getByText(/^2 tickets/)).toHaveTextContent("300")

    await user.click(remove("General"))
    expect(quantity("General")).toHaveTextContent("1")
    expect(screen.getByText(/^1 ticket ·/)).toBeInTheDocument()
  })

  it("the book button is disabled until a ticket is chosen, and asks a visitor to sign in", async () => {
    const user = open()
    const book = screen.getByRole("button", { name: "Sign in and book now" })
    expect(book).toBeDisabled()

    await user.click(add("General"))
    expect(book).toBeEnabled()
  })

  it("stops at the organizer's max per order (boundary: 2 of max 2)", async () => {
    const user = open()

    await user.click(add("VIP"))
    await user.click(add("VIP"))

    expect(quantity("VIP")).toHaveTextContent("2")
    expect(add("VIP")).toBeDisabled()
  })

  it("stops at 10 tickets per booking (boundary) and says why", async () => {
    const user = open()

    for (let i = 0; i < 10; i++) await user.click(add("General"))

    expect(quantity("General")).toHaveTextContent("10")
    expect(add("General")).toBeDisabled()
    expect(screen.getByText("Maximum 10 tickets per booking.")).toBeInTheDocument()
  })

  it("a sold-out type says so and can't be added", () => {
    open([{ ...general, available: 0 }])

    expect(screen.getByText(/Sold out/)).toBeInTheDocument()
    expect(add("General")).toBeDisabled()
  })

  it("a type whose sale hasn't started can't be added yet", () => {
    open([{ ...general, saleStart: new Date(Date.now() + DAY).toISOString() }])

    expect(screen.getByText(/On sale from/)).toBeInTheDocument()
    expect(add("General")).toBeDisabled()
  })

  it("a visitor who presses book gets the log in window", async () => {
    const user = open()

    await user.click(add("General"))
    await user.click(screen.getByRole("button", { name: "Sign in and book now" }))

    const dialog = screen.getByRole("dialog", { hidden: true })
    expect(dialog).toHaveAttribute("open")
    expect(within(dialog).getByRole("heading", { name: "Log in to book", hidden: true })).toBeInTheDocument()
  })

  it("a logged-in participant who gets 'sold out' from the backend sees the message and can try again", async () => {
    loginAs("PARTICIPANT", 20)
    mockBackend({ message: 'Not enough "General" tickets left (1 left).' }, 409)
    const user = open()

    await user.click(add("General"))
    await user.click(add("General"))
    await user.click(screen.getByRole("button", { name: "Book now" }))

    expect(await screen.findByRole("alert")).toHaveTextContent("1 left")
    expect(screen.getByRole("button", { name: "Book now" })).toBeEnabled()
  })
})
