// The 3D standing arena, in the same style as the theatre: a dark hall, warm golden spotlights,
// a wooden stage with red velvet curtains, burgundy seats on dark steps around the floor,
// and a soft glow. It is empty: no people, no poster. The ticket areas are marked on the floor.
// Two camera views, like the theatre:
//   "map"  – above and behind the floor, the stage at the top of the picture
//   "zone" – standing in the middle of one area at eye height, looking at the stage
// Drag to look around, scroll to zoom the map, click an area to pick it.
import * as THREE from "three"
import { EffectComposer } from "three/addons/postprocessing/EffectComposer.js"
import { OutputPass } from "three/addons/postprocessing/OutputPass.js"
import { RenderPass } from "three/addons/postprocessing/RenderPass.js"
import { UnrealBloomPass } from "three/addons/postprocessing/UnrealBloomPass.js"
import { chairGeometry, disposeGroup, textTexture } from "./parts"

const EYE = 1.7 // eye height of a standing person
const SH = 1.6 // stage height
const ease = (t) => (t < 0.5 ? 4 * t * t * t : 1 - (-2 * t + 2) ** 3 / 2)

export default class ArenaScene {
  /** host: element to draw in. onZoneClick(key), onZoneHover(key | null). */
  constructor(host, { onZoneClick, onZoneHover } = {}) {
    this.host = host
    this.onZoneClick = onZoneClick
    this.onZoneHover = onZoneHover
    this.mode = "map"
    this.zoom = 1
    this.yaw = 0
    this.pitch = 0
    this.fly = null
    this.dirty = true
    this.pads = []
    this.reduceMotion = matchMedia("(prefers-reduced-motion: reduce)").matches

    const renderer = new THREE.WebGLRenderer({ antialias: true, powerPreference: "high-performance" })
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
    renderer.toneMapping = THREE.ACESFilmicToneMapping
    renderer.toneMappingExposure = 1.05
    renderer.domElement.className = "venue3d__canvas"
    host.appendChild(renderer.domElement)
    this.renderer = renderer

    const scene = new THREE.Scene()
    scene.background = new THREE.Color("#07060c")
    scene.fog = new THREE.Fog("#07060c", 70, 190)
    this.scene = scene
    this.camera = new THREE.PerspectiveCamera(55, 1, 0.1, 500)
    this.composer = new EffectComposer(renderer)
    this.composer.addPass(new RenderPass(scene, this.camera))
    this.bloom = new UnrealBloomPass(new THREE.Vector2(256, 256), 0.5, 0.5, 0.82)
    this.composer.addPass(this.bloom)
    this.composer.addPass(new OutputPass())

    // same lights as the theatre: soft plum fill and a warm key light
    scene.add(new THREE.HemisphereLight("#a9a3c4", "#140e18", 0.9))
    const sun = new THREE.DirectionalLight("#ffe9d0", 0.6)
    sun.position.set(6, 30, 40)
    scene.add(sun)

    this.chairShape = chairGeometry()

    this.cam = { pos: new THREE.Vector3(0, 30, 60), look: new THREE.Vector3() }
    this.#listen()
    this.resizeObserver = new ResizeObserver(() => this.#resize())
    this.resizeObserver.observe(host)
    this.#resize()
    this.#loop()
  }

  /** Build the arena (only when the drawing changes). arena: see arenaForEvent() in arenaModel.js */
  setLayout(arena) {
    const key = JSON.stringify(arena)
    if (key === this.layoutKey) return
    this.layoutKey = key
    if (this.world) {
      this.scene.remove(this.world)
      disposeGroup(this.world, [this.chairShape])
    }
    this.arena = arena
    const world = new THREE.Group()
    const W = arena.width
    const D = arena.depth
    const X = (x) => x - W / 2 // arena metres -> world (0 in the middle); z = metres from the stage end
    const mat = (color, opts = {}) => new THREE.MeshStandardMaterial({ color, roughness: 0.8, ...opts })
    const add = (geometry, material, x, y, z) => {
      const mesh = new THREE.Mesh(geometry, material)
      mesh.position.set(x, y, z)
      world.add(mesh)
      return mesh
    }
    add.world = world

    // dark hall floor, and the standing floor (polished dark wood, a little lighter)
    const ground = add(new THREE.PlaneGeometry(W + 60, D + 60), mat("#1a1016", { roughness: 1 }), 0, -0.01, D / 2)
    ground.rotation.x = -Math.PI / 2
    const floor = add(new THREE.PlaneGeometry(W, D), mat("#2a1a14", { roughness: 0.45 }), 0, 0, D / 2)
    floor.rotation.x = -Math.PI / 2

    // soft warm house lights over the floor
    for (const z of [D * 0.3, D * 0.75]) {
      const house = new THREE.PointLight("#ffd9b0", 140, Math.max(W, D), 1.5)
      house.position.set(0, 16, z)
      world.add(house)
    }

    this.#buildStands(add, mat, W, D)
    this.#buildStage(world, add, mat, arena)
    this.#buildZones(add, mat, arena, X)
    this.#buildObjects(add, mat, arena, X)

    this.scene.add(world)
    this.world = world
    const pose = this.#pose()
    this.cam.pos.copy(pose.pos)
    this.cam.look.copy(pose.look)
    this.dirty = true
  }

  /** Dark stepped stands on both sides and at the back, with the theatre's burgundy chairs (empty). */
  #buildStands(add, mat, W, D) {
    const step = mat("#3a3440", { roughness: 0.95 })
    const STEPS = 8
    const RISE = 0.45
    const TREAD = 0.9
    const GAP = 3 // walkway between the floor and the first step
    for (let i = 0; i < STEPS; i++) {
      const y = RISE * (i + 1)
      const out = GAP + TREAD * (i + 0.5)
      add(new THREE.BoxGeometry(TREAD, y, D + out), step, -W / 2 - out, y / 2, D / 2 + out / 2)
      add(new THREE.BoxGeometry(TREAD, y, D + out), step, W / 2 + out, y / 2, D / 2 + out / 2)
      add(new THREE.BoxGeometry(W + 2 * out, y, TREAD), step, 0, y / 2, D + out)
    }

    // chairs on every step, facing the floor (one instanced mesh, like the theatre)
    const places = []
    for (let i = 0; i < STEPS; i++) {
      const y = RISE * (i + 1)
      const out = GAP + TREAD * (i + 0.5)
      for (let z = 0.6; z < D + out - 0.4; z += 0.6) {
        places.push([-W / 2 - out, y, z, Math.PI / 2], [W / 2 + out, y, z, -Math.PI / 2])
      }
      for (let x = -W / 2 - out + 0.6; x < W / 2 + out - 0.4; x += 0.6) places.push([x, y, D + out, Math.PI])
    }
    const chairs = new THREE.InstancedMesh(
      this.chairShape,
      new THREE.MeshStandardMaterial({ color: "#7a1626", roughness: 0.55, metalness: 0.05 }),
      places.length,
    )
    const m = new THREE.Matrix4()
    const q = new THREE.Quaternion()
    const up = new THREE.Vector3(0, 1, 0)
    const one = new THREE.Vector3(1, 1, 1)
    places.forEach(([x, y, z, turn], i) => {
      m.compose(new THREE.Vector3(x, y, z), q.setFromAxisAngle(up, turn), one)
      chairs.setMatrixAt(i, m)
    })
    chairs.raycast = () => {}
    add.world.add(chairs)

    // dark walls so the hall feels closed
    const back = GAP + TREAD * STEPS
    const wall = mat("#120f18", { roughness: 0.95 })
    const H = 22
    add(new THREE.BoxGeometry(1, H, D + back + 2), wall, -W / 2 - back - 0.5, H / 2, D / 2 + back / 2)
    add(new THREE.BoxGeometry(1, H, D + back + 2), wall, W / 2 + back + 0.5, H / 2, D / 2 + back / 2)
    add(new THREE.BoxGeometry(W + 2 * back + 2, H, 1), wall, 0, H / 2, D + back + 0.5)
    add(new THREE.BoxGeometry(W + 2 * back + 2, H + 4, 1), wall, 0, (H + 4) / 2, -0.5)
  }

  /** The theatre's stage, sized to the drawing: wooden deck, red velvet curtains, dark frame, warm spotlights. */
  #buildStage(world, add, mat, arena) {
    const sw = arena.stage.width
    const sd = arena.stage.depth
    const half = sw / 2
    const wood = mat("#3b2416", { roughness: 0.4 })
    const velvet = (opts = {}) => mat("#8c0f22", { roughness: 0.85, side: THREE.DoubleSide, ...opts })
    const frame = mat("#2a1a10")
    const top = SH + 10 // height of the curtains

    // stage deck: straight, with a rounded front, or with a runway into the crowd
    const shape = arena.stage.shape ?? "rect"
    if (shape === "round") {
      const side = sd * 0.6
      const outline = new THREE.Shape()
      outline.moveTo(-half, 0)
      outline.lineTo(half, 0)
      outline.lineTo(half, side)
      outline.absellipse(0, side, half, sd - side, 0, Math.PI, false)
      outline.lineTo(-half, 0)
      const deck = new THREE.ExtrudeGeometry(outline, { depth: SH, bevelEnabled: false, curveSegments: 40 })
      deck.rotateX(Math.PI / 2) // shape y -> world z, extrude goes down
      add(deck, wood, 0, SH, 0)
    } else {
      add(new THREE.BoxGeometry(sw, SH, sd), wood, 0, SH / 2, sd / 2)
      add(new THREE.BoxGeometry(sw + 0.1, 0.12, 0.12), frame, 0, SH, sd) // front edge
    }
    const runway = shape === "thrust" ? arena.stage.runway : null
    if (runway) {
      add(new THREE.BoxGeometry(runway.width, SH, runway.length), wood, 0, SH / 2, sd + runway.length / 2)
      const lip = mat("#c9a46a", { roughness: 0.3, metalness: 0.6 })
      add(new THREE.BoxGeometry(0.06, 0.06, runway.length), lip, -runway.width / 2, SH, sd + runway.length / 2)
      add(new THREE.BoxGeometry(0.06, 0.06, runway.length), lip, runway.width / 2, SH, sd + runway.length / 2)
      const tip = new THREE.SpotLight("#ffe6c0", 160, 40, 0.3, 0.6, 1.4)
      tip.position.set(0, 16, sd + runway.length + 6)
      tip.target.position.set(0, SH, sd + runway.length - 1)
      world.add(tip, tip.target)
    }

    // curtains with soft folds: a full back curtain and two side curtains, then the top border
    const curtain = (w, h, x, y, z, depth = 0.25) => {
      const g = new THREE.PlaneGeometry(w, h, Math.max(8, Math.round(w * 6)), 1)
      const p = g.attributes.position
      for (let i = 0; i < p.count; i++) p.setZ(i, Math.sin(p.getX(i) * 3.2) * depth)
      g.computeVertexNormals()
      add(g, velvet(), x, y, z)
    }
    curtain(sw, top - SH, 0, SH + (top - SH) / 2, 0.4, 0.18)
    const side = Math.min(5, sw * 0.2)
    curtain(side, top - SH, -(half - side / 2), SH + (top - SH) / 2, sd * 0.35)
    curtain(side, top - SH, half - side / 2, SH + (top - SH) / 2, sd * 0.35)
    add(new THREE.PlaneGeometry(sw, 2.4), velvet(), 0, top - 1.2, sd * 0.35 + 0.05)

    // dark frame around the stage opening
    add(new THREE.BoxGeometry(sw + 2, 1.2, 1), frame, 0, top + 0.6, sd * 0.35)
    add(new THREE.BoxGeometry(1.2, top + 1.2, 1), frame, -(half + 0.6), (top + 1.2) / 2, sd * 0.35)
    add(new THREE.BoxGeometry(1.2, top + 1.2, 1), frame, half + 0.6, (top + 1.2) / 2, sd * 0.35)

    // warm golden spotlights on the stage, like the theatre
    const count = Math.max(2, Math.min(5, Math.round(sw / 7)))
    for (let i = 0; i < count; i++) {
      const x = -half + ((i + 0.5) * sw) / count
      const spot = new THREE.SpotLight(i % 2 ? "#ffe6c0" : "#ffcf8a", 200, 60, 0.45, 0.6, 1.4)
      spot.position.set(x, 18, sd + 12)
      spot.target.position.set(x * 0.5, SH, sd * 0.4)
      world.add(spot, spot.target)
    }

    // low front-of-stage barrier at the edge of the security pit (around the runway too)
    if (runway) {
      const sideW = (sw + 4 - runway.width - 3) / 2
      const off = (runway.width + 3) / 2 + sideW / 2
      add(new THREE.BoxGeometry(sideW, 1.1, 0.08), frame, -off, 0.55, sd + 1.4)
      add(new THREE.BoxGeometry(sideW, 1.1, 0.08), frame, off, 0.55, sd + 1.4)
      for (const x of [-(runway.width + 3) / 2, (runway.width + 3) / 2]) {
        add(new THREE.BoxGeometry(0.08, 1.1, runway.length + 0.1), frame, x, 0.55, sd + 1.4 + runway.length / 2)
      }
      add(new THREE.BoxGeometry(runway.width + 3, 1.1, 0.08), frame, 0, 0.55, sd + runway.length + 1.5)
    } else {
      add(new THREE.BoxGeometry(sw + 4, 1.1, 0.08), frame, 0, 0.55, sd + 1.4)
    }
  }

  /** The ticket areas: tinted floor with glowing edges, the area name on the floor, dark rails around it. */
  #buildZones(add, mat, arena, X) {
    this.pads = []
    this.zonePos = new Map()
    const rail = mat("#2a1a10", { roughness: 0.5, metalness: 0.3 })

    arena.zones.forEach((zone, index) => {
      const cx = X(zone.x + zone.w / 2)
      const cz = zone.y + zone.h / 2
      this.zonePos.set(zone.key, { x: cx, z: cz })

      const round = zone.shape === "ellipse"
      // tinted floor (clickable)
      const padShape = round ? new THREE.CircleGeometry(0.5, 64) : new THREE.PlaneGeometry(zone.w - 0.2, zone.h - 0.2)
      if (round) padShape.scale(zone.w - 0.2, zone.h - 0.2, 1)
      const pad = add(
        padShape,
        new THREE.MeshStandardMaterial({
          color: zone.color,
          emissive: zone.color,
          emissiveIntensity: 0.1,
          transparent: true,
          opacity: 0.28,
          roughness: 0.6,
        }),
        cx,
        0.015 + index * 0.002,
        cz,
      )
      pad.rotation.x = -Math.PI / 2
      pad.userData.key = zone.key
      this.pads.push(pad)

      // glowing edge line (soft glow from the bloom, like the theatre's marker)
      const edge = new THREE.MeshBasicMaterial({ color: zone.color, toneMapped: false })
      if (round) {
        const ring = new THREE.RingGeometry(1 - 0.12 / Math.min(zone.w, zone.h), 1, 72)
        ring.scale(zone.w / 2 - 0.15, zone.h / 2 - 0.15, 1)
        add(ring, edge, cx, 0.03, cz).rotation.x = -Math.PI / 2
      }
      for (const [w, d, x, z] of round ? [] : [
        [zone.w - 0.2, 0.1, cx, zone.y + 0.15],
        [zone.w - 0.2, 0.1, cx, zone.y + zone.h - 0.15],
        [0.1, zone.h - 0.2, X(zone.x) + 0.15, cz],
        [0.1, zone.h - 0.2, X(zone.x + zone.w) - 0.15, cz],
      ]) {
        const line = add(new THREE.PlaneGeometry(w, d), edge, x, 0.03, z)
        line.rotation.x = -Math.PI / 2
      }

      // area name on the floor near the back of the area
      const labelW = Math.min(zone.w * 0.7, 9)
      const label = add(
        new THREE.PlaneGeometry(labelW, labelW / 4),
        new THREE.MeshBasicMaterial({
          map: textTexture((zone.label || zone.name).toUpperCase(), { w: 1024, h: 256, bg: "rgba(0,0,0,0)", color: "#f4efe6", size: 150 }),
          transparent: true,
          depthWrite: false,
        }),
        cx,
        0.04,
        round ? cz + zone.h * 0.22 : zone.y + zone.h - Math.min(1.6, zone.h * 0.22),
      )
      label.rotation.x = -Math.PI / 2

      // dark wooden rails (1.1 m) around the area, with posts every 2.3 m
      if (round) {
        this.#roundRail(add, rail, cx, cz, zone.w / 2, zone.h / 2)
        return
      }
      const x0 = X(zone.x)
      const x1 = X(zone.x + zone.w)
      for (const [w, d, x, z] of [
        [zone.w, 0.07, cx, zone.y],
        [zone.w, 0.07, cx, zone.y + zone.h],
        [0.07, zone.h, x0, cz],
        [0.07, zone.h, x1, cz],
      ]) {
        add(new THREE.BoxGeometry(w, 0.07, d), rail, x, 1.1, z)
      }
      for (const [from, to, fixed, alongX] of [
        [x0, x1, zone.y, true],
        [x0, x1, zone.y + zone.h, true],
        [zone.y, zone.y + zone.h, x0, false],
        [zone.y, zone.y + zone.h, x1, false],
      ]) {
        const n = Math.max(1, Math.round(Math.abs(to - from) / 2.3))
        for (let i = 0; i <= n; i++) {
          const t = from + ((to - from) * i) / n
          add(new THREE.BoxGeometry(0.07, 1.1, 0.07), rail, alongX ? t : fixed, 0.55, alongX ? fixed : t)
        }
      }
    })
    this.#highlight()
  }

  /** Rail around a round area: short straight pieces between posts along the ellipse. */
  #roundRail(add, rail, cx, cz, rx, rz) {
    const around = Math.PI * (3 * (rx + rz) - Math.sqrt((3 * rx + rz) * (rx + 3 * rz))) // ellipse perimeter
    const n = Math.max(10, Math.round(around / 2.3))
    const point = (i) => {
      const a = (i / n) * Math.PI * 2
      return [cx + rx * Math.cos(a), cz + rz * Math.sin(a)]
    }
    for (let i = 0; i < n; i++) {
      const [x0, z0] = point(i)
      const [x1, z1] = point(i + 1)
      const length = Math.hypot(x1 - x0, z1 - z0)
      const bar = add(new THREE.BoxGeometry(length + 0.05, 0.07, 0.07), rail, (x0 + x1) / 2, 1.1, (z0 + z1) / 2)
      bar.rotation.y = -Math.atan2(z1 - z0, x1 - x0)
      add(new THREE.BoxGeometry(0.07, 1.1, 0.07), rail, x0, 0.55, z0)
    }
  }

  /**
   * Venue objects in the theatre style: dark wooden booths with a warm counter and a lit sign
   * (bar, merch, toilets, first aid), doorways for the entrance, and a glowing green sign over the exits.
   */
  #buildObjects(add, mat, arena, X) {
    const wood = mat("#2a1a10", { roughness: 0.6 })
    const counter = mat("#3b2416", { roughness: 0.35 })
    const brass = mat("#c9a46a", { roughness: 0.3, metalness: 0.7 })
    const SIGNS = {
      bar: ["BAR", "#ffcf8a"],
      toilets: ["WC", "#f4efe6"],
      entrance: ["ENTRANCE", "#cfe0ff"],
      exit: ["EXIT", "#3ddc84"],
      merch: ["MERCH", "#ffcf8a"],
      firstaid: ["+ FIRST AID", "#ff6b7a"],
    }
    for (const object of arena.objects ?? []) {
      const [text, color] = SIGNS[object.type] ?? [object.type.toUpperCase(), "#f4efe6"]
      const cx = X(object.x + object.w / 2)
      const cz = object.y + object.h / 2
      const door = object.type === "entrance" || object.type === "exit"
      let signY

      if (door) {
        // a dark door frame (two posts and a beam) with the doors in it
        const H = 3.2
        add(new THREE.BoxGeometry(0.35, H, object.h), wood, X(object.x) + 0.18, H / 2, cz)
        add(new THREE.BoxGeometry(0.35, H, object.h), wood, X(object.x + object.w) - 0.18, H / 2, cz)
        add(new THREE.BoxGeometry(object.w, 0.4, object.h), wood, cx, H - 0.2, cz)
        add(new THREE.BoxGeometry(object.w - 0.7, H - 0.4, 0.08), mat(object.type === "exit" ? "#173525" : "#1d2433"), cx, (H - 0.4) / 2, cz)
        signY = H + 0.45
      } else {
        // booth: walls, a counter in front, a brass edge
        const H = object.type === "toilets" ? 2.8 : 2.4
        add(new THREE.BoxGeometry(object.w, H, object.h), wood, cx, H / 2, cz)
        add(new THREE.BoxGeometry(object.w + 0.2, 0.1, object.h + 0.5), counter, cx, 1.1, cz)
        add(new THREE.BoxGeometry(object.w + 0.2, 0.05, 0.05), brass, cx, 1.16, cz + object.h / 2 + 0.25)
        add(new THREE.BoxGeometry(object.w + 0.2, 0.05, 0.05), brass, cx, 1.16, cz - object.h / 2 - 0.25)
        signY = H + 0.5
      }

      // lit sign on top, readable from both sides
      const signW = Math.min(object.w, Math.max(1.6, text.length * 0.42))
      const map = textTexture(object.label ? object.label.toUpperCase() : text, { w: 1024, h: 256, bg: "#0d0a10", color, size: 170 })
      const face = new THREE.MeshBasicMaterial({ map, toneMapped: false })
      for (const turn of [0, Math.PI]) {
        const sign = add(new THREE.PlaneGeometry(signW, signW / 4), face, cx, signY, cz + (turn ? -0.06 : 0.06))
        sign.rotation.y = turn
      }
      add(new THREE.BoxGeometry(signW + 0.12, signW / 4 + 0.12, 0.1), wood, cx, signY, cz)
      if (object.type === "exit") {
        const glow = new THREE.PointLight("#3ddc84", 6, 6, 2)
        glow.position.set(cx, signY, cz + 0.6)
        add.world.add(glow)
      }
    }
  }

  /** The chosen area gets a stronger tint, and the camera stands there in "zone" view. */
  setSelected(key) {
    if (key === this.selected) return
    this.selected = key
    this.#highlight()
    if (this.mode === "zone") this.#flyTo(1.6)
  }

  setMode(mode) {
    if (mode === this.mode) return
    this.mode = mode
    this.#flyTo(mode === "zone" ? 2 : 1.4)
  }

  #highlight() {
    for (const pad of this.pads) {
      const on = pad.userData.key === this.selected || pad.userData.key === this.hoverKey
      pad.material.opacity = on ? 0.55 : 0.28
      pad.material.emissiveIntensity = on ? 0.35 : 0.1
    }
    this.dirty = true
  }

  dispose() {
    cancelAnimationFrame(this.frame)
    this.resizeObserver.disconnect()
    this.cleanup?.()
    if (this.world) disposeGroup(this.world)
    this.chairShape.dispose()
    this.composer.dispose()
    this.renderer.dispose()
    this.renderer.domElement.remove()
  }

  // ---------- camera ----------
  #pose() {
    const A = this.arena
    const stageLook = new THREE.Vector3(0, SH + 3, A.stage.depth * 0.5)
    const zone = this.zonePos?.get(this.selected)
    if (this.mode === "zone" && zone) {
      return { pos: new THREE.Vector3(zone.x, EYE, zone.z), look: stageLook }
    }
    const size = Math.max(A.width * 0.75, A.depth * 0.8) * this.zoom
    return {
      pos: new THREE.Vector3(0, size * 0.62 + 5, A.depth + size * 0.22),
      look: new THREE.Vector3(0, 0, A.depth * 0.46),
    }
  }

  #flyTo(seconds) {
    if (!this.arena) return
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
      lift: this.mode === "zone" ? 4 : 1,
    }
  }

  // ---------- input ----------
  #listen() {
    const el = this.renderer.domElement
    const drag = { on: false, x: 0, y: 0, moved: 0 }
    let hoverFrame = 0

    const hitZone = (e) => {
      if (!this.pads.length) return null
      const r = el.getBoundingClientRect()
      const ray = new THREE.Raycaster()
      ray.setFromCamera(
        new THREE.Vector2(((e.clientX - r.left) / r.width) * 2 - 1, -((e.clientY - r.top) / r.height) * 2 + 1),
        this.camera,
      )
      const hit = ray.intersectObjects(this.pads, false)[0]
      return hit ? hit.object.userData.key : null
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
        const wide = this.mode === "zone" ? 1.5 : 0.6
        this.yaw = Math.max(-wide, Math.min(wide, this.yaw - dx * 0.004))
        this.pitch = Math.max(-0.5, Math.min(0.45, this.pitch - dy * 0.003))
        this.dirty = true
        return
      }
      if (e.pointerType !== "mouse" || hoverFrame) return
      hoverFrame = requestAnimationFrame(() => {
        hoverFrame = 0
        const key = hitZone(e)
        if (key !== this.hoverKey) {
          this.hoverKey = key
          el.style.cursor = key != null ? "pointer" : ""
          this.#highlight()
          this.onZoneHover?.(key)
        }
      })
    }
    const up = (e) => {
      if (!drag.on) return
      drag.on = false
      if (drag.moved > 6) return
      const key = hitZone(e)
      if (key != null) this.onZoneClick?.(key)
    }
    const leave = () => {
      if (this.hoverKey != null) {
        this.hoverKey = null
        this.#highlight()
        this.onZoneHover?.(null)
      }
    }
    const wheel = (e) => {
      if (this.mode !== "map" || !this.arena) return
      e.preventDefault()
      this.zoom = Math.max(0.45, Math.min(1.5, this.zoom * (e.deltaY > 0 ? 1.08 : 0.92)))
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

  // Draws only when something changed (camera move, hover, new layout).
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
      if (this.dirty && this.arena) {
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
