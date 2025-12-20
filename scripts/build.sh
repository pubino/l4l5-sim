#!/bin/bash
#
# build.sh - Compile and package Lagrange L4/L5 Simulator
#
set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"
BUILD_DIR="$PROJECT_DIR/build"
DIST_DIR="$PROJECT_DIR/dist"

echo "=== Lagrange L4/L5 Simulator Build Script ==="
echo "Project directory: $PROJECT_DIR"

# Clean previous builds
rm -rf "$BUILD_DIR" "$DIST_DIR"
mkdir -p "$BUILD_DIR" "$DIST_DIR"

# Compile Java sources
echo "Compiling Java sources..."

cd "$PROJECT_DIR"
javac -d "$BUILD_DIR" \
    -sourcepath . \
    -Xlint:-deprecation -Xlint:-removal \
    astro/galaxy/L4L5.java \
    astro/galaxy/L4L5Canvas.java \
    astro/galaxy/Body3d.java \
    myutil/AppletFrame.java \
    myutil/GL.java \
    myutil/SL.java \
    myutil/Format.java

# Create JAR file
echo "Creating JAR file..."
cd "$BUILD_DIR"
jar cfe "$DIST_DIR/L4L5Sim.jar" astro.galaxy.L4L5 astro/ myutil/

echo "Build complete!"
echo "JAR file: $DIST_DIR/L4L5Sim.jar"
echo ""
echo "To run: java -jar $DIST_DIR/L4L5Sim.jar"
