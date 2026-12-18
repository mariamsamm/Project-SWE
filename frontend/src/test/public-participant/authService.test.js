// UNIT TESTS - sign up and log in (authService.js). Sign up logs in at once (no email verification).
import { describe, expect, it } from "vitest"
import { getSession, login, logout, requireSession, signup, validateSignup } from "../../services/authService"
import { mockBackend, sentBody } from "../helpers"

const goodForm = {
  name: "Layla Shaheen",
  email: "  Layla@EventHub.com ",
  phone: "",
  dateOfBirth: "2005-03-01",
  password: "EventHub#2026",
  confirmPassword: "EventHub#2026",
}

const backendUser = { id: 20, fullName: "Layla Shaheen", email: "layla@eventhub.com", role: "PARTICIPANT", active: true }

describe("validateSignup", () => {
  it("accepts a complete form", () => {
    expect(validateSignup(goodForm)).toEqual({})
  })

  it("password boundary: 7 characters refused, 8 accepted", () => {
    expect(validateSignup({ ...goodForm, password: "Abcd12!", confirmPassword: "Abcd12!" }).password).toMatch(/8/)
    expect(validateSignup({ ...goodForm, password: "Abcde12!", confirmPassword: "Abcde12!" }).password).toBeUndefined()
  })

  it.each([
    ["no uppercase", "eventhub#2026"],
    ["no number", "EventHub#Pass"],
    ["no symbol", "EventHub2026"],
    ["a space", "Event Hub#2026"],
  ])("refuses a password with %s", (_, password) => {
    expect(validateSignup({ ...goodForm, password, confirmPassword: password }).password).toBeDefined()
  })

  it("finds every empty or wrong field", () => {
    const errors = validateSignup({ name: " ", email: "layla", dateOfBirth: "", password: "", confirmPassword: "x" })

    expect(Object.keys(errors).sort()).toEqual(["confirmPassword", "dateOfBirth", "email", "name", "password"])
  })

  it("refuses a date of birth in the future", () => {
    expect(validateSignup({ ...goodForm, dateOfBirth: "2999-01-01" }).dateOfBirth).toMatch(/past/)
  })
})

describe("login / logout", () => {
  it("logs in, sends a clean email and keeps the session", async () => {
    const fetchMock = mockBackend(backendUser)

    const session = await login("  LAYLA@eventhub.com", "EventHub#2026")

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/auth\/login$/)
    expect(sentBody(fetchMock)).toEqual({ email: "layla@eventhub.com", password: "EventHub#2026" })
    expect(session).toMatchObject({ id: 20, role: "PARTICIPANT" })
    expect(getSession()).toMatchObject({ id: 20 })
  })

  it("a wrong password shows the backend's message and keeps nobody logged in", async () => {
    mockBackend({ status: 401, message: "Invalid email or password." }, 401)

    await expect(login("layla@eventhub.com", "nope")).rejects.toThrow("Invalid email or password.")
    expect(getSession()).toBeNull()
  })

  it("logout clears the session", async () => {
    mockBackend(backendUser)
    await login("layla@eventhub.com", "EventHub#2026")

    logout()

    expect(getSession()).toBeNull()
    expect(() => requireSession()).toThrow("Please log in first.")
  })

  it("requireSession refuses the wrong role", async () => {
    mockBackend(backendUser)
    await login("layla@eventhub.com", "EventHub#2026")

    expect(() => requireSession("ADMIN")).toThrow("Your account can't do this.")
  })
})

describe("signup", () => {
  it("creates the account and logs in at once", async () => {
    const fetchMock = mockBackend(backendUser)

    const session = await signup(goodForm)

    expect(sentBody(fetchMock)).toMatchObject({ fullName: "Layla Shaheen", email: "layla@eventhub.com", phone: null })
    expect(session.id).toBe(20)
  })

  it("does not call the backend when the form has errors", async () => {
    const fetchMock = mockBackend(backendUser)

    await expect(signup({ ...goodForm, confirmPassword: "Other#2026" })).rejects.toMatchObject({
      fieldErrors: { confirmPassword: "Passwords do not match." },
    })
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it("an email that is already used is shown on the email field (409)", async () => {
    mockBackend({ message: "This email is already registered. Please log in." }, 409)

    await expect(signup(goodForm)).rejects.toMatchObject({
      fieldErrors: { email: "This email is already registered. Please log in." },
    })
  })
})
