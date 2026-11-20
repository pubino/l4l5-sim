"""The equilateral initial conditions and leapfrog update from L4L5 and L4L5Canvas."""

import json
from dataclasses import dataclass
from math import atan2, cos, isfinite, pow, sin, sqrt, tau
from typing import cast

G = 1.177e-4
RADII = (100 * 0.0046, 100 * 0.0004758, 100 * 0.0004027)
SOFTENING = sum(RADII) / 300
SOFTENING_CUBED = SOFTENING * SOFTENING * SOFTENING
PATH_POINTS = 100
Vector = tuple[float, float]


class JavaRandom:
    """The 48-bit generator used by java.util.Random.nextDouble."""

    def __init__(self, seed: int) -> None:
        self.state = seed ^ 0x5DEECE66D

    def _bits(self, count: int) -> int:
        self.state = (self.state * 0x5DEECE66D + 11) & ((1 << 48) - 1)
        return self.state >> (48 - count)

    def random(self) -> float:
        return ((self._bits(26) << 27) + self._bits(27)) / (1 << 53)


@dataclass
class Body:
    mass: float
    position: Vector
    velocity: Vector
    radius: float
    acceleration: Vector = (0.0, 0.0)


def _distance(a: Vector, b: Vector) -> float:
    dx, dy = a[0] - b[0], a[1] - b[1]
    return sqrt(dx * dx + dy * dy)


class Simulation:
    def __init__(
        self,
        masses: tuple[float, float, float],
        eccentricity: float,
        dt: float,
        kicks: bool,
    ) -> None:
        positions = ((0.0, 0.0), (1.0, 0.0), (0.5, sqrt(3) / 2))
        total_mass = masses[0] + masses[1] + masses[2]
        x_center = (masses[1] + masses[2] * 0.5) / total_mass
        y_center = masses[2] * positions[2][1] / total_mass

        self.bodies: list[Body] = []
        self.paths: list[list[Vector]] = []
        for (x, y), mass, radius in zip(positions, masses, RADII, strict=True):
            x, y = x - x_center, y - y_center
            theta = atan2(y, x)
            r = sqrt(x * x + y * y)
            semi_latus_rectum = r * (1 + eccentricity)
            c = G * total_mass * pow(r, 3)
            speed = sqrt(semi_latus_rectum * c) / r if r else 0.0
            velocity = (-speed * sin(theta), speed * cos(theta))
            self.bodies.append(Body(mass, (x, y), velocity, radius))
            orbit = []
            for index in range(PATH_POINTS):
                angle = tau * index / PATH_POINTS
                scale = 1 + eccentricity * cos(angle - theta)
                orbit.append(
                    (
                        cos(angle) * semi_latus_rectum / scale,
                        sin(angle) * semi_latus_rectum / scale,
                    )
                )
            self.paths.append(orbit)

        self.initial_velocities = [body.velocity for body in self.bodies]
        vx, vy = self.initial_velocities[1]
        self.kick_size = 0.0000025 * sqrt(vx * vx + vy * vy)
        self.random = JavaRandom(524)
        self.kicks = kicks
        self.dt = dt
        self.elapsed = 0.0
        self.steps = 0
        self.crossed = False
        self._accelerate()

    def _accelerate(self) -> None:
        for body in self.bodies:
            x, y = body.position
            ax, ay = 0.0, 0.0
            for other in self.bodies:
                if other is body:
                    continue
                distance = _distance(body.position, other.position)
                denominator = max(distance * distance * distance, SOFTENING_CUBED)
                ax -= G * other.mass * (x - other.position[0]) / denominator
                ay -= G * other.mass * (y - other.position[1]) / denominator
            body.acceleration = (ax, ay)

    def _kick(self) -> None:
        for body in self.bodies[1:]:
            angle = tau * self.random.random()
            vx, vy = body.velocity
            body.velocity = (
                vx + self.kick_size * cos(angle),
                vy + self.kick_size * sin(angle),
            )

    def advance(self, steps: int) -> None:
        if type(steps) is not int or not 1 <= steps <= 2000:
            raise ValueError("Use 1 to 2,000 steps per update.")
        dt = self.dt
        for _ in range(steps):
            self.steps += 1
            self.elapsed += dt
            if self.kicks and self.steps % 10000 == 0:
                self._kick()
            if not self.crossed:
                x, y = self.bodies[1].position
                vx, vy = self.bodies[1].velocity
                old_angle = atan2(y, x)
                predicted_angle = atan2(y + vy * dt, x + vx * dt)
                x3, y3 = self.bodies[2].position
                old_x = cos(old_angle) * x3 + sin(old_angle) * y3
                old_y = -sin(old_angle) * x3 + cos(old_angle) * y3

            for body in self.bodies:
                vx, vy = body.velocity
                ax, ay = body.acceleration
                vx += ax * dt / 2
                vy += ay * dt / 2
                x, y = body.position
                body.position = (x + vx * dt, y + vy * dt)
                body.velocity = (vx, vy)

            if not self.crossed and old_x > 0:
                x3, y3 = self.bodies[2].position
                new_y = -sin(predicted_angle) * x3 + cos(predicted_angle) * y3
                self.crossed = old_y * new_y < 0

            self._accelerate()
            for body in self.bodies:
                vx, vy = body.velocity
                ax, ay = body.acceleration
                body.velocity = (vx + ax * dt / 2, vy + ay * dt / 2)

        if not all(
            isfinite(value)
            for body in self.bodies
            for value in (*body.position, *body.velocity)
        ):
            raise ValueError(
                "The orbit exceeded the numerical range. Try a smaller step."
            )

    def _energy(self) -> float:
        kinetic, potential = 0.0, 0.0
        for body in self.bodies:
            vx, vy = body.velocity
            kinetic += body.mass * (vx * vx + vy * vy)
            for other in self.bodies:
                if other is body:
                    continue
                distance = _distance(body.position, other.position)
                if distance == 0:
                    return float("nan")
                potential -= G * other.mass * body.mass / distance
        return 1e6 * (kinetic + potential)

    def frame(self) -> tuple[int, float, float, bool, list[Vector]]:
        return (
            self.steps,
            self.elapsed,
            self._energy(),
            self.crossed,
            [body.position for body in self.bodies],
        )

    def reference(self) -> tuple[list[list[Vector]], list[Vector], tuple[float, ...]]:
        return self.paths, self.initial_velocities, RADII


def create(parameters: str) -> Simulation:
    values = json.loads(parameters, parse_int=float)
    if (
        not isinstance(values, list)
        or len(values) != 6
        or not all(type(value) is float and isfinite(value) for value in values)
    ):
        raise ValueError("Enter finite masses, eccentricity and time step.")
    m0, m1, m2, eccentricity, dt, kicks = cast(list[float], values)
    if not all(0 <= mass <= 1e9 for mass in (m0, m1, m2)) or m0 + m1 + m2 == 0:
        raise ValueError(
            "Use masses from 0 to 1 billion, with at least one positive mass."
        )
    if not 0 <= eccentricity < 1:
        raise ValueError("Use an eccentricity from 0 up to but below 1.")
    if not 1e-7 <= dt <= 0.1 or kicks not in (0, 1):
        raise ValueError("Use a time step between 0.0000001 and 0.1 years.")
    return Simulation((m0, m1, m2), eccentricity, dt, bool(kicks))
