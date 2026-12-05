// The realistic 3D theatre: real chairs, a lit stage, glow (bloom) and two camera views.
//   "map"  – above and behind the audience, like a printed seat map (stage at the top)
//   "seat" – sitting in one seat at eye height, looking at the stage
// Drag to look around, scroll to zoom the map, click a chair to pick it.
import * as THREE from "three"
import { EffectComposer } from "three/addons/postprocessing/EffectComposer.js"
import { OutputPass } from "three/addons/postprocessing/OutputPass.js"
import { RenderPass } from "three/addons/postprocessing/RenderPass.js"
import { UnrealBloomPass } from "three/addons/postprocessing/UnrealBloomPass.js"
import { buildTheatreStage, chairGeometry, disposeGroup } from "./parts"
import { theatreLayout } from "./theatreLayout"

const EYE = 1.18 // eye height when sitting
const ease = (t) => (t < 0.5 ? 4 * t * t * t : 1 - (-2 * t + 2) ** 3 / 2)

export default class TheatreScene {
  /**
   * host: element to draw in
   * onSeatClick(id), onSeatHover(id | null): called when the user clicks / points at a chair
   */
  constructor(host, { onSeatClick, onSeatHover } = {}) {
    this.host = host
    this.onSeatClick = onSeatClick
    this.onSeatHover = onSeatHover
    this.mode = "map"
    this.zoom = 1
    this.yaw = 0
    this.pitch = 0
    this.fly = null
    this.dirty = true
    this.seatIndex = new Map() // seat id -> chair instance
    this.reduceMotion = matchMedia("(prefers-reduced-motion: reduce)").matches

    // renderer + glow
    const renderer = new THREE.WebGLRenderer({ antialias: true, powerPreference: "high-performance" })
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
    renderer.toneMapping = THREE.ACESFilmicToneMapping
    renderer.toneMappingExposure = 1.05
    renderer.domElement.className = "venue3d__canvas"
    host.appendChild(renderer.domElement)
    this.renderer = renderer

    const scene = new THREE.Scene()
    scene.background = new THREE.Color("#07060c")
    scene.fog = new THREE.Fog("#07060c", 40, 110)
    this.scene = scene

    this.camera = new THREE.PerspectiveCamera(55, 1, 0.1, 400)
    this.composer = new EffectComposer(renderer)
    this.composer.addPass(new RenderPass(scene, this.camera))
    this.bloom = new UnrealBloomPass(new THREE.Vector2(256, 256), 0.5, 0.5, 0.82)
    this.composer.addPass(this.bloom)
    this.composer.addPass(new OutputPass())

    // lights that stay for every layout
    scene.add(new THREE.HemisphereLight("#a9a3c4", "#140e18", 0.9))
    // soft house lights over the audience
    const house = new THREE.PointLight("#ffd9b0", 120, 60, 1.6)
    house.position.set(0, 14, 14)
    scene.add(house)
    const sun = new THREE.DirectionalLight("#ffe9d0", 0.6)
    sun.position.set(6, 20, 14)
    scene.add(sun)
    for (const [x, color] of [
      [-7, "#ffcf8a"],
      [7, "#ffcf8a"],
      [0, "#ffe6c0"],
    ]) {
      const spot = new THREE.SpotLight(color, 160, 45, 0.45, 0.6, 1.4)
      spot.position.set(x, 16, 10)
      spot.target.position.set(x * 0.4, 1, -3)
      scene.add(spot, spot.target)
    }

    this.chairShape = chairGeometry()
    this.treadShape = new THREE.BoxGeometry(1, 1, 1).translate(0, -0.5, 0)

    // glowing ring above the chosen seat (only in the map view)
    this.marker = new THREE.Mesh(
      new THREE.TorusGeometry(0.34, 0.05, 12, 48),
      new THREE.MeshBasicMaterial({ color: "#d4ff5e", toneMapped: false }),
    )
    this.marker.rotation.x = Math.PI / 2
    this.marker.visible = false
    scene.add(this.marker)

    this.cam = { pos: new THREE.Vector3(0, 20, 30), look: new THREE.Vector3() }
    this.#listen()
    this.resizeObserver = new ResizeObserver(() => this.#resize())
    this.resizeObserver.observe(host)
    this.#resize()
    this.#loop()
  }

  /** Build the hall for this seat map (only when the layout changes). */
  setLayout(map, title) {
    const key = `${map.cols ?? map.perRow}|${map.rows.join(",")}|${title}|${map.seats.map((seat) => `${seat.id}:${seat.col ?? seat.number}`).join(",")}`
    if (key === this.layoutKey) return
    this.layoutKey = key
    if (this.world) {
      this.scene.remove(this.world)
      disposeGroup(this.world, [this.chairShape, this.treadShape])
    }
    const layout = theatreLayout(map)
    this.layout = layout
    this.seatPos = new Map(layout.seats.map((s) => [s.id, s]))
    this.seatIndex = new Map(layout.seats.map((s, i) => [s.id, i]))
    this.seatIds = layout.seats.map((s) => s.id)

    const world = new THREE.Group()
    buildTheatreStage(world, { width: layout.width, title })

    // carpet floor
    const floor = new THREE.Mesh(
      new THREE.PlaneGeometry(160, 160),
      new THREE.MeshStandardMaterial({ color: "#1a1016", roughness: 1 }),
    )
    floor.rotation.x = -Math.PI / 2
    world.add(floor)

    // chairs + the stepped floor under each row, all instanced (one draw call each)
    const count = layout.seats.length
    this.chairs = new THREE.InstancedMesh(
      this.chairShape,
      new THREE.MeshStandardMaterial({ roughness: 0.55, metalness: 0.05 }),
      count,
    )
    const treads = new THREE.InstancedMesh(
      this.treadShape,
      new THREE.MeshStandardMaterial({ color: "#3a3440", roughness: 0.95 }),
      count,
    )
    const m = new THREE.Matrix4()
    const q = new THREE.Quaternion()
    const up = new THREE.Vector3(0, 1, 0)
    layout.seats.forEach((s, i) => {
      q.setFromAxisAngle(up, s.rot)
      m.compose(new THREE.Vector3(s.x, s.y, s.z), q, new THREE.Vector3(1, 1, 1))
      this.chairs.setMatrixAt(i, m)
      m.compose(new THREE.Vector3(s.x, s.y + 0.02, s.z), q, new THREE.Vector3(0.64, Math.max(0.06, s.y + 0.02), 1))
      treads.setMatrixAt(i, m)
      this.chairs.setColorAt(i, new THREE.Color("#7a1626"))
    })
    this.chairs.computeBoundingSphere()
    world.add(treads, this.chairs)
    this.scene.add(world)
    this.world = world

    // start in the map view without flying in from nowhere
    const pose = this.#pose()
    this.cam.pos.copy(pose.pos)
    this.cam.look.copy(pose.look)
    this.dirty = true
  }

  /** colorOf(seatId) -> css colour. Called whenever seat statuses change. */
  paint(colorOf) {
    if (!this.chairs) return
    const c = new THREE.Color()
    this.seatIds.forEach((id, i) => this.chairs.setColorAt(i, c.set(colorOf(id))))
    this.chairs.instanceColor.needsUpdate = true
    this.dirty = true
  }

  /** The seat the camera sits in (seat view) and the ring marks (map view). */
  setFocus(seatId) {
    if (seatId === this.focusId) return
    this.focusId = seatId
    const s = this.seatPos?.get(seatId)
    this.marker.visible = !!s && this.mode === "map"
    if (s) this.marker.position.set(s.x, s.y + 1.35, s.z)
    if (this.mode === "seat") this.#flyTo(1.6)
    this.dirty = true
  }

  setMode(mode) {
    if (mode === this.mode) return
    this.mode = mode
    this.marker.visible = mode === "map" && !!this.seatPos?.get(this.focusId)
    this.bloom.strength = mode === "map" ? 0.5 : 0.38
    this.#flyTo(mode === "seat" ? 2 : 1.4)
  }

  dispose() {
    cancelAnimationFrame(this.frame)
    this.resizeObserver.disconnect()
    this.cleanup?.()
    if (this.world) disposeGroup(this.world)
    this.chairShape.dispose()
    this.treadShape.dispose()
    this.marker.geometry.dispose()
    this.marker.material.dispose()
    this.composer.dispose()
    this.renderer.dispose()
    this.renderer.domElement.remove()
  }

  // ---------- camera ----------
  #pose() {
    const L = this.layout
    const focus = new THREE.Vector3(L.focus.x, L.focus.y, L.focus.z)
    const seat = this.seatPos.get(this.focusId)
    if (this.mode === "seat" && seat) {
      const eye = new THREE.Vector3(seat.x, seat.y + EYE, seat.z)
      eye.add(new THREE.Vector3().subVectors(eye, focus).setY(0).normalize().multiplyScalar(0.16)) // sit back a little
      return { pos: eye, look: focus }
    }
    // map view: above and behind the audience, stage at the top of the picture
    const r = L.radius * this.zoom
    return {
      pos: new THREE.Vector3(0, r * 0.95 + 5, L.centre.z + r * 1.05 + 4),
      look: new THREE.Vector3(0, 0.5, L.centre.z - r * 0.55),
    }
  }

  #flyTo(seconds) {
    if (!this.layout) return
    const to = this.#pose()
    this.yaw = 0
    this.pitch = 0
    this.fly = {
      from: this.cam.pos.clone(),
      lookFrom: this.cam.look.clone(),
      to: to.pos,
      lookTo: to.look,
      t: 0,
      dur: this.reduceMotion ? 0.01 : seconds,
      lift: this.mode === "seat" ? 3 : 1,
    }
  }

  // ---------- input ----------
  #listen() {
    const el = this.renderer.domElement
    const drag = { on: false, x: 0, y: 0, moved: 0 }
    let hoverFrame = 0

    const hitSeat = (e) => {
      if (!this.chairs) return null
      const r = el.getBoundingClientRect()
      const ray = new THREE.Raycaster()
      ray.setFromCamera(
        new THREE.Vector2(((e.clientX - r.left) / r.width) * 2 - 1, -((e.clientY - r.top) / r.height) * 2 + 1),
        this.camera,
      )
      const hit = ray.intersectObject(this.chairs, false)[0]
      return hit ? this.seatIds[hit.instanceId] : null
    }

    const down = (e) => {
      drag.on = true
      drag.x = e.clientX
      drag.y = e.clientY
      drag.moved = 0
      el.setPointerCapture(e.pointerId)
    }
    const move = (e) => {
      if (drag.on) {
        const dx = e.clientX - drag.x
        const dy = e.clientY - drag.y
        drag.moved += Math.abs(dx) + Math.abs(dy)
        drag.x = e.clientX
        drag.y = e.clientY
        const wide = this.mode === "seat" ? 1.5 : 0.6
        this.yaw = Math.max(-wide, Math.min(wide, this.yaw - dx * 0.004))
        this.pitch = Math.max(-0.5, Math.min(0.45, this.pitch - dy * 0.003))
        this.dirty = true
        return
      }
      if (e.pointerType !== "mouse" || hoverFrame) return
      hoverFrame = requestAnimationFrame(() => {
        hoverFrame = 0
        const id = hitSeat(e)
        if (id !== this.hoverId) {
          this.hoverId = id
          el.style.cursor = id != null ? "pointer" : ""
          this.onSeatHover?.(id)
        }
      })
    }
    const up = (e) => {
      if (!drag.on) return
      drag.on = false
      if (drag.moved > 6) return
      const id = hitSeat(e)
      if (id != null) this.onSeatClick?.(id)
    }
    const leave = () => {
      if (this.hoverId != null) {
        this.hoverId = null
        this.onSeatHover?.(null)
      }
    }
    const wheel = (e) => {
      if (this.mode !== "map" || !this.layout) return
      e.preventDefault()
      this.zoom = Math.max(0.45, Math.min(1.4, this.zoom * (e.deltaY > 0 ? 1.08 : 0.92)))
      const to = this.#pose()
      this.cam.pos.copy(to.pos)
      this.cam.look.copy(to.look)
      this.dirty = true
    }

    el.addEventListener("pointerdown", down)
    el.addEventListener("pointermove", move)
    el.addEventListener("pointerup", up)
    el.addEventListener("pointercancel", () => (drag.on = false))
    el.addEventListener("pointerleave", leave)
    el.addEventListener("wheel", wheel, { passive: false })
    this.cleanup = () => cancelAnimationFrame(hoverFrame)
  }

  #resize() {
    const w = this.host.clientWidth || 1
    const h = this.host.clientHeight || 1
    this.renderer.setSize(w, h)
    this.composer.setSize(w, h)
    this.camera.aspect = w / h
    this.camera.updateProjectionMatrix()
    this.dirty = true
  }

  // Draw only when something changed (saves battery when nobody touches it).
  #loop() {
    let last = performance.now()
    const tick = (now) => {
      const dt = Math.min((now - last) / 1000, 0.05)
      last = now
      if (this.fly) {
        const f = this.fly
        f.t = Math.min(1, f.t + dt / f.dur)
        const k = ease(f.t)
        this.cam.pos.lerpVectors(f.from, f.to, k).y += Math.sin(Math.PI * k) * f.lift
        this.cam.look.lerpVectors(f.lookFrom, f.lookTo, k)
        if (f.t >= 1) this.fly = null
        this.dirty = true
      }
      if (this.marker.visible) {
        this.marker.rotation.z += dt * 1.5
        this.marker.position.y += Math.sin(now / 300) * 0.002
        this.dirty = true
      }
      if (this.dirty && this.layout) {
        this.camera.position.copy(this.cam.pos)
        this.camera.lookAt(this.cam.look)
        this.camera.rotateOnWorldAxis(new THREE.Vector3(0, 1, 0), this.yaw)
        this.camera.rotateX(this.pitch)
        this.composer.render()
        this.dirty = false
      }
      this.frame = requestAnimationFrame(tick)
    }
    this.frame = requestAnimationFrame(tick)
  }
}
