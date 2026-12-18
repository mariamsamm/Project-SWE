// UNIT TESTS - the organizer's seat layout editor model (seatEditorModel.js).
import { describe, expect, it } from "vitest"
import { MAX_COLS, MAX_ROWS, fillAll, isWalkway, makeLayout, paint, resize, toggleWalkway } from "../../Components/seatEditorModel"

const seatsOf = (layout, key) => layout.cells.flat().filter((cell) => cell === key).length

describe("makeLayout (first layout when the seat map is turned on)", () => {
  const tickets = [
    { key: "general", price: 100, capacity: 30 },
    { key: "vip", price: 500, capacity: 10 },
  ]

  it("puts the most expensive section in the front row", () => {
    const layout = makeLayout(tickets)
    expect(layout.cells[0].filter(Boolean).every((cell) => cell === "vip")).toBe(true)
  })

  it("gives every ticket type exactly its capacity in seats", () => {
    const layout = makeLayout(tickets)
    expect(seatsOf(layout, "vip")).toBe(10)
    expect(seatsOf(layout, "general")).toBe(30)
  })

  it("keeps a walkway in the middle (20 seats + 1 walkway column)", () => {
    const layout = makeLayout(tickets)
    expect(layout.cols).toBe(21)
    expect(layout.aisleCols).toEqual([10])
    expect(layout.cells.every((r) => r[10] === null)).toBe(true)
  })

  it("an event with no tickets still gets one empty row", () => {
    const layout = makeLayout([])
    expect(layout.rows).toBe(1)
    expect(layout.cells[0].every((cell) => cell === null)).toBe(true)
  })
})

describe("editing the layout", () => {
  const small = () => makeLayout([{ key: "a", price: 1, capacity: 4 }], 4) // 1 row: a a _ a a

  it("resize keeps the size inside the limits (boundary)", () => {
    const layout = resize(small(), 999, 999, "a")
    expect(layout.rows).toBe(MAX_ROWS)
    expect(layout.cols).toBe(MAX_COLS)
    expect(resize(small(), 0, 0, "a").rows).toBe(1)
    expect(resize(small(), 0, 0, "a").cols).toBe(2)
  })

  it("toggleWalkway turns a column into a walkway and back into seats", () => {
    const on = toggleWalkway(small(), "col", 0, "a")
    expect(isWalkway(on, 0, 0)).toBe(true)
    expect(on.cells[0][0]).toBeNull()

    const off = toggleWalkway(on, "col", 0, "a")
    expect(isWalkway(off, 0, 0)).toBe(false)
    expect(off.cells[0][0]).toBe("a")
  })

  it("paint changes one seat but never a walkway", () => {
    const layout = small()
    const painted = paint(layout, 0, 0, "b")
    expect(painted.cells[0][0]).toBe("b")
    expect(layout.cells[0][0]).toBe("a") // the old layout is not changed
    expect(paint(layout, 0, 2, "b")).toBe(layout) // column 2 is the walkway
  })

  it("fillAll with onlyEmpty keeps seats that are already painted", () => {
    const layout = paint(resize(small(), 2, 5, null), 1, 0, "b")
    const filled = fillAll(layout, "c", true)
    expect(filled.cells[0][0]).toBe("a")
    expect(filled.cells[1][0]).toBe("b")
    expect(filled.cells[1][1]).toBe("c")
  })
})
