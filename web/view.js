/** @typedef {import("./protocol").Vector} Vector */
/** @typedef {import("./protocol").Frame} Frame */
/** @typedef {import("./protocol").Reference} Reference */

const canvas = document.querySelector("canvas");
const context = canvas?.getContext("2d");
const center = /** @type {HTMLSelectElement} */ (document.querySelector("#center-on"));
const trails = /** @type {HTMLInputElement} */ (document.querySelector("#trails"));
const paths = /** @type {HTMLInputElement} */ (document.querySelector("#paths"));
const velocities = /** @type {HTMLInputElement} */ (document.querySelector("#velocities"));
const iteration = document.querySelector("#iteration");
const elapsed = document.querySelector("#time");
const energy = document.querySelector("#energy");
const crossing = document.querySelector("#crossing");
const timeFormat = new Intl.NumberFormat("en", { maximumFractionDigits: 7 });
const colors = ["#ffce67", "#76baff", "#91ebdb"];
const MAX_TRAIL_FRAMES = 240;
let halfWidth = 2;
let orbitWidth = 2;
let velocityWidth = 8;
let initialAngle = 0;
/** @type {Reference | undefined} */
let reference;
/** @type {Frame | undefined} */
let current;
/** @type {Vector[][]} */
let history = [];

/**
 * @param {Reference} data
 * @param {Frame} frame
 */
export function setReference(data, frame) {
  reference = data;
  history = [];
  const third = frame[4][2];
  initialAngle = Math.atan2(third[1], third[0]);
  orbitWidth = Math.max(1.35, 1.25 * Math.max(...data[0].flat().map(([x, y]) => Math.hypot(x, y))));
  velocityWidth = Math.max(1, 1.25 * Math.max(...data[1].map(([x, y]) => Math.hypot(x, y))));
  halfWidth = velocities.checked ? velocityWidth : orbitWidth;
}

/** @param {Frame} frame */
export function draw(frame) {
  current = frame;
  history.push(frame[4]);
  if (history.length > MAX_TRAIL_FRAMES) history.shift();
  if (iteration) iteration.textContent = String(frame[0]);
  if (elapsed) elapsed.textContent = timeFormat.format(frame[1]);
  if (energy) energy.textContent = Number.isFinite(frame[2]) ? frame[2].toExponential(4) : "—";
  if (crossing) crossing.textContent = frame[3] ? "Observed" : "—";
  render();
}

/**
 * @param {number} width
 * @param {Vector[]} points
 * @param {number} focus
 * @param {number} angle
 */
function projection(width, points, focus, angle) {
  const c = Math.cos(angle);
  const s = Math.sin(angle);
  const [cx, cy] = focus < 0 ? [0, 0] : points[focus];
  const scale = width / (2 * halfWidth);
  /** @param {Vector} point */
  return ([x, y]) => [
    width / 2 + scale * (c * (x - cx) + s * (y - cy)),
    width / 2 - scale * (-s * (x - cx) + c * (y - cy)),
  ];
}

/** @param {Vector[]} points @param {number} focus */
function heading(points, focus) {
  if (focus < 0) return 0;
  return Math.atan2(points[focus][1], points[focus][0]);
}

function render() {
  if (!canvas || !context || !current || !reference) return;
  const [orbits, initialVelocities, radii] = reference;
  const focus = Number(center.value);
  const showVelocity = velocities.checked;
  const points = showVelocity ? initialVelocities : current[4];
  const angle = showVelocity ? initialAngle : heading(points, focus);
  const project = projection(canvas.width, points, focus, angle);
  context.fillStyle = "#000";
  context.fillRect(0, 0, canvas.width, canvas.height);

  if (!showVelocity && paths.checked) {
    context.strokeStyle = "#8795a3";
    for (const orbit of orbits) {
      context.beginPath();
      for (const point of orbit) {
        const [x, y] = project(point);
        context.lineTo(x, y);
      }
      context.closePath();
      context.stroke();
    }
  }

  if (!showVelocity && trails.checked) {
    context.globalAlpha = 0.45;
    for (const past of history) {
      const projectPast = projection(canvas.width, past, focus, heading(past, focus));
      past.forEach((point, index) => {
        if (!context) return;
        const [x, y] = projectPast(point);
        context.fillStyle = colors[index];
        context.fillRect(x, y, 2, 2);
      });
    }
    context.globalAlpha = 1;
  }

  points.forEach((point, index) => {
    if (!context || !canvas || !current) return;
    const [x, y] = project(point);
    const radius = showVelocity ? 5 : Math.min(19, Math.max(4, radii[index] * canvas.width / (2 * halfWidth)));
    context.fillStyle = index === 2 && current[3] && !showVelocity ? "#66ed77" : colors[index];
    context.beginPath();
    context.arc(x, y, radius, 0, 2 * Math.PI);
    context.fill();
  });
}

for (const element of [center, trails, paths]) element.addEventListener("change", render);
velocities.addEventListener("change", () => {
  halfWidth = velocities.checked ? velocityWidth : orbitWidth;
  trails.disabled = velocities.checked;
  paths.disabled = velocities.checked;
  render();
});
document.querySelector("#zoom-in")?.addEventListener("click", () => {
  halfWidth = Math.max(0.002, halfWidth / 2);
  render();
});
document.querySelector("#zoom-out")?.addEventListener("click", () => {
  halfWidth = Math.min(1e9, halfWidth * 2);
  render();
});
