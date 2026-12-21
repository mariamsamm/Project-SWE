// COMPONENT TEST - the "Ushers" tab of the organizer's Manage event page (EventUshersTab.jsx),
// used the way an organizer would: choosing an usher, pressing Add and Remove.
// The backend is faked: each URL answers like the real API would.
import { render, screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it, vi } from "vitest"
import EventUshersTab from "../../Components/EventUshersTab"
import { loginAs } from "../helpers"

const omar = { id: 1, fullName: "Omar Adel", email: "omar@eventhub.com", phone: "01001112222", active: true }
const sara = { id: 2, fullName: "Sara Nabil", email: "sara@eventhub.com", active: true }
const old = { id: 3, fullName: "Old Usher", email: "old@eventhub.com", active: false }

/** Fake backend for organizer 7, event 5. `working` = ushers already at the event. */
function fakeBackend(working, { failAssign = false } = {}) {
  let atEvent = [...working]
  const fetchMock = vi.fn(async (url, options = {}) => {
    const method = options.method ?? "GET"
    const reply = (status, body) => ({ ok: status < 300, status, text: async () => (body ? JSON.stringify(body) : "") })

    if (method === "GET" && url.endsWith("/api/organizers/7/ushers")) return reply(200, [omar, sara, old])
    if (method === "GET" && url.endsWith("/api/organizers/7/events/5/ushers")) return reply(200, atEvent)

    const assign = url.match(/\/events\/5\/ushers\/(\d+)$/)
    if (assign && method === "POST") {
      if (failAssign) return reply(409, { message: "This usher already works at this event." })
      atEvent = [...atEvent, [omar, sara].find((u) => u.id === Number(assign[1]))]
      return reply(200, {})
    }
    if (assign && method === "DELETE") {
      atEvent = atEvent.filter((u) => u.id !== Number(assign[1]))
      return reply(204)
    }
    return reply(404, { message: "Not found" })
  })
  vi.stubGlobal("fetch", fetchMock)
  return fetchMock
}

function open() {
  loginAs("ORGANIZER", 7)
  const onMessage = vi.fn()
  render(<EventUshersTab event={{ id: 5, title: "Cairo Jazz Night" }} onMessage={onMessage} />)
  return { onMessage, user: userEvent.setup() }
}

describe("EventUshersTab", () => {
  it("loads the ushers working at the event and the ones that can be added", async () => {
    fakeBackend([omar])
    open()

    expect(await screen.findByText("Working at this event (1)")).toBeInTheDocument()
    expect(screen.getByText("Omar Adel")).toBeInTheDocument()
    // only active ushers who are not already working here can be chosen
    const options = screen.getAllByRole("option").map((option) => option.textContent)
    expect(options).toEqual(["Choose an usher…", "Sara Nabil (sara@eventhub.com)"])
  })

  it("shows a friendly line when no usher works at the event yet", async () => {
    fakeBackend([])
    open()

    expect(await screen.findByText(/No ushers yet/)).toBeInTheDocument()
  })

  it("Add is disabled until an usher is chosen, then adds them to the list", async () => {
    const fetchMock = fakeBackend([omar])
    const { onMessage, user } = open()
    await screen.findByText("Working at this event (1)")
    const addButton = screen.getByRole("button", { name: "Add" })
    expect(addButton).toBeDisabled()

    await user.selectOptions(screen.getByRole("combobox"), "2")
    await user.click(addButton)

    expect(await screen.findByText("Working at this event (2)")).toBeInTheDocument()
    expect(onMessage).toHaveBeenCalledWith('Sara Nabil will scan tickets at "Cairo Jazz Night".')
    expect(fetchMock).toHaveBeenCalledWith(
      expect.stringMatching(/\/api\/organizers\/7\/events\/5\/ushers\/2$/),
      expect.objectContaining({ method: "POST" })
    )
  })

  it("when everyone already works here, the list says so and is disabled", async () => {
    fakeBackend([omar, sara])
    open()

    expect(await screen.findByText("Every usher already works here")).toBeInTheDocument()
    expect(screen.getByRole("combobox")).toBeDisabled()
  })

  it("Remove takes the usher off the event", async () => {
    fakeBackend([omar, sara])
    const { onMessage, user } = open()

    await user.click(await screen.findByRole("button", { name: "Remove Omar Adel from this event" }))

    expect(await screen.findByText("Working at this event (1)")).toBeInTheDocument()
    expect(screen.queryByText("Omar Adel")).not.toBeInTheDocument()
    expect(onMessage).toHaveBeenCalledWith("Omar Adel was removed from this event.")
  })

  it("an error from the backend is shown to the organizer", async () => {
    fakeBackend([], { failAssign: true })
    const { onMessage, user } = open()
    await screen.findByText(/No ushers yet/)

    await user.selectOptions(screen.getByRole("combobox"), "1")
    await user.click(screen.getByRole("button", { name: "Add" }))

    await vi.waitFor(() => expect(onMessage).toHaveBeenCalledWith("This usher already works at this event."))
  })
})
