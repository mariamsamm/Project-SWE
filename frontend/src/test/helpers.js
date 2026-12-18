// Shared helpers for the frontend tests.
import { vi } from "vitest"

const SESSION_KEY = "eventhub.session"

/** Pretend someone is logged in (the services read the session from sessionStorage). */
export function loginAs(role, id = 1, name = "Test User") {
  sessionStorage.setItem(SESSION_KEY, JSON.stringify({ id, name, email: "test@eventhub.com", role }))
}

/** Fake backend: every fetch() answers with this status and JSON body. Returns the mock to inspect calls. */
export function mockBackend(body, status = 200) {
  const fetchMock = vi.fn(async () => ({
    ok: status >= 200 && status < 300,
    status,
    text: async () => (body === undefined ? "" : JSON.stringify(body)),
  }))
  vi.stubGlobal("fetch", fetchMock)
  return fetchMock
}

/** The JSON body sent in call number i of the fetch mock. */
export function sentBody(fetchMock, i = 0) {
  return JSON.parse(fetchMock.mock.calls[i][1].body)
}
