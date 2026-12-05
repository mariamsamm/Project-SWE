// Realistic building blocks for the 3D venue: chairs, glowing text screens and the theatre stage.
import * as THREE from "three"
import { mergeGeometries } from "three/addons/utils/BufferGeometryUtils.js"

/** One real-looking chair: cushion, tilted backrest, two armrests and a pedestal. It faces +z. */
export function chairGeometry() {
  const parts = []
  const box = (w, h, d, x, y, z, tilt = 0) => {
    const g = new THREE.BoxGeometry(w, h, d)
    if (tilt) g.rotateX(tilt)
    g.translate(x, y, z)
    parts.push(g)
  }
  box(0.5, 0.09, 0.44, 0, 0.44, 0.03) // cushion
  box(0.5, 0.58, 0.08, 0, 0.76, -0.2, -0.16) // backrest
  box(0.05, 0.05, 0.4, -0.27, 0.62, 0) // armrests
  box(0.05, 0.05, 0.4, 0.27, 0.62, 0)
  box(0.05, 0.2, 0.05, -0.27, 0.52, 0.12)
  box(0.05, 0.2, 0.05, 0.27, 0.52, 0.12)
  box(0.1, 0.4, 0.1, 0, 0.2, -0.04) // pedestal
  const chair = mergeGeometries(parts)
  parts.forEach((g) => g.dispose())
  return chair
}

/** Text painted on a canvas (for screens). Long text shrinks to fit. */
export function textTexture(text, { w = 1024, h = 512, color = "#ffffff", bg = "#101018", size = 150 } = {}) {
  const canvas = document.createElement("canvas")
  canvas.width = w
  canvas.height = h
  const ctx = canvas.getContext("2d")
  ctx.fillStyle = bg
  ctx.fillRect(0, 0, w, h)
  ctx.fillStyle = color
  ctx.textAlign = "center"
  ctx.textBaseline = "middle"
  let px = size
  do {
    ctx.font = `${px}px "Bebas Neue", Impact, sans-serif`
    px -= 6
  } while (ctx.measureText(text).width > w * 0.88 && px > 30)
  ctx.fillText(text, w / 2, h / 2 + 6)
  const texture = new THREE.CanvasTexture(canvas)
  texture.colorSpace = THREE.SRGBColorSpace
  texture.anisotropy = 4
  return texture
}

/**
 * Theatre stage at the front (z < 0): wooden stage, folded red curtains,
 * a dark frame and a glowing screen with the event name.
 * `width` grows with the hall so wide halls still get a stage that fits.
 */
export function buildTheatreStage(group, { width = 24, title = "TONIGHT · LIVE" } = {}) {
  const mat = (color, opts = {}) => new THREE.MeshStandardMaterial({ color, roughness: 0.6, ...opts })
  const add = (geometry, material, x, y, z) => {
    const mesh = new THREE.Mesh(geometry, material)
    mesh.position.set(x, y, z)
    group.add(mesh)
    return mesh
  }
  const half = width / 2

  add(new THREE.BoxGeometry(width, 1.3, 9), mat("#3b2416", { roughness: 0.4 }), 0, 0.65, -4) // stage floor

  // curtains with soft folds
  const curtain = (w, x) => {
    const g = new THREE.PlaneGeometry(w, 11, 60, 1)
    const p = g.attributes.position
    for (let i = 0; i < p.count; i++) p.setZ(i, Math.sin(p.getX(i) * 3.2) * 0.25)
    g.computeVertexNormals()
    add(g, mat("#8c0f22", { roughness: 0.85, side: THREE.DoubleSide }), x, 6.8, -0.6)
  }
  curtain(5, -(half - 2.4))
  curtain(5, half - 2.4)
  add(new THREE.PlaneGeometry(width, 2.4), mat("#8c0f22", { side: THREE.DoubleSide }), 0, 11.2, -0.55)

  // frame around the stage
  add(new THREE.BoxGeometry(width + 2, 1.2, 1), mat("#2a1a10"), 0, 12.6, -0.8)
  add(new THREE.BoxGeometry(1.2, 13, 1), mat("#2a1a10"), -(half + 0.6), 6.5, -0.8)
  add(new THREE.BoxGeometry(1.2, 13, 1), mat("#2a1a10"), half + 0.6, 6.5, -0.8)

  // screen with the event name (glows thanks to bloom)
  const screenW = Math.max(6, Math.min(width - 11, 16)) // fits between the curtains
  const screen = add(
    new THREE.PlaneGeometry(screenW, screenW / 2),
    new THREE.MeshBasicMaterial({ map: textTexture(title.toUpperCase()), toneMapped: false }),
    0,
    6.2,
    -8.3,
  )
  screen.renderOrder = 1

  // dark side walls and back wall so the hall feels closed
  const wall = mat("#120f18", { roughness: 0.95 })
  add(new THREE.BoxGeometry(width + 40, 26, 1), wall, 0, 13, -9)
}

/** Free everything a group holds (geometries, materials, textures). */
export function disposeGroup(group, keep = []) {
  group.traverse((object) => {
    if (object.geometry && !keep.includes(object.geometry)) object.geometry.dispose()
    if (object.material) {
      ;[].concat(object.material).forEach((material) => {
        material.map?.dispose()
        material.dispose()
      })
    }
  })
}
