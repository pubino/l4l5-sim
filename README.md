# Lagrange L4/L5 Simulator

[Run in your browser](https://pubino.github.io/l4l5-sim/).

The Python model preserves the original leading equilateral start, softened leapfrog update,
and 100 samples per reference path. **Step** runs one time step. **Warp** sets the steps per
displayed frame. The velocity kicks use a fixed Java-compatible seed so resets repeat the same
run. Use **Initial velocities** to inspect the desktop app's original-state view.

The browser accepts masses from 0 to 1 billion Earth masses, eccentricities from 0 up to but
below 1, steps from 0.0000001 to 0.1 years, and up to 2,000 steps per frame.

Part of [Prof. Robert Vanderbei's Java Applications](https://pubino.github.io/vanderbei-apps#l4l5-sim).

A Java-based N-body gravitational simulator by Professor Robert Vanderbei, Princeton University, for studying Trojan asteroid dynamics at Lagrange points L4 and L5. This simulation demonstrates how small bodies can remain stable in 60-degree leading and trailing positions relative to a planet.

## Overview

This simulation models:
- A three-body system (Sun, Jupiter-mass planet, Saturn-mass planet or Trojan asteroids)
- Lagrange point L4/L5 equilibrium configurations
- The effect of orbital eccentricity on stability
- Trojan asteroid horseshoe and tadpole orbits
- Midpoint (Leapfrog) integration

## Running the Application

### Prerequisites

- Java 11 or later (tested with Java 25)

### Quick Start

From the `l4l5-sim` directory:

```bash
# Build and run
make run

# Or build the macOS app and double-click it
make app
open dist/L4L5Simulator.app
```

### Usage

1. Set initial parameters:
   - **m0**: Sun mass (default: 333000 Earth masses)
   - **m1**: Primary planet mass (default: 318 - Jupiter)
   - **m2**: Secondary body mass (default: 95.2 - Saturn)
   - **ecc**: Orbital eccentricity

2. Adjust simulation parameters:
   - **dt**: Time step for numerical integration
   - **warp**: Speed multiplier (steps per display update)
   - **center on**: Body index to center the view (-1 for center of mass)

3. Click **Start** to begin the animation
4. Use **Pause/Play** to control the simulation
5. Use **+/-** buttons to zoom in/out
6. Toggle **Show/Hide Trails** to see orbital paths
7. Use **Orig/Current** to toggle between the initial velocities and current positions

## Development

### Project Structure

```
l4l5-sim/
├── astro/galaxy/
│   ├── L4L5.java            # Main application (JApplet-based GUI)
│   ├── L4L5Canvas.java      # Animation canvas and physics engine
│   └── Body3d.java          # 3D celestial body class
├── myutil/
│   ├── AppletFrame.java     # Frame wrapper for running applets standalone
│   ├── GL.java              # Graphics library for 2D drawing
│   ├── SL.java              # String/number parsing utilities
│   └── Format.java          # Number formatting utilities
├── scripts/
│   ├── build.sh             # Build JAR file
│   ├── create-app-bundle.sh # Create macOS .app bundle
│   ├── setup-notarization.sh# Setup Apple credentials
│   └── sign-and-notarize.sh # Sign and notarize for distribution
├── Makefile                 # Build automation
├── README.md
└── .gitignore
```

### Building with Make

```bash
make           # Build JAR file
make app       # Build macOS app bundle
make run       # Build and run
make clean     # Clean build artifacts
make distclean # Clean everything
```

## Scientific Background

### Lagrange Points

The L4 and L5 Lagrange points are stable equilibrium positions in the restricted three-body problem. They are located 60 degrees ahead of and behind a planet in its orbit. Objects at these points experience balanced gravitational forces from the Sun and planet, allowing them to maintain their relative position.

### Trojan Asteroids

Jupiter has thousands of Trojan asteroids at its L4 and L5 points. These asteroids execute small oscillations around the Lagrange points in "tadpole" orbits, or larger "horseshoe" orbits that encompass both L4 and L5.

### Stability Criterion

The Java application prints a stability expression based on the masses. For three bodies in an equilateral triangle configuration, stability depends on the mass ratios:

```
32*m2*(m0+m1) + 27*(m0-m1)^2 - 23*(m0+m1)^2 >= 0
```

### Physics Features

- **Midpoint (Leapfrog)**: Symplectic integrator for energy conservation
- **Random walk perturbations**: Optional small velocity perturbations to test stability
- **Rotating reference frame**: View centered on any body

## History

This simulator was originally written as a Java Applet for web browsers. It has been updated to run as a standalone desktop application.

## Browser development

Preview the static page locally using Docker or Python 3.13 with uv.

```sh
docker-compose up --build preview
# Or build and serve directly
uv sync --locked
uv run python scripts/build_site.py
uv run python -m http.server 8000 --bind 127.0.0.1 --directory build/site
```

Run the Java parity tests, Chromium tests, and lint and type checks used in CI.

```sh
docker-compose run --build --rm -T js-check
docker-compose run --build --rm -T test
```
