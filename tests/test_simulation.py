import json
import math
import subprocess
import tempfile
import unittest
from pathlib import Path

from web.simulation import create

ROOT = Path(__file__).resolve().parents[1]
CASES = [
    [333000, 318, 95.2, 0, 0.0001, 1],
    [1000, 100, 15, 0.45, 0.002, 1],
    [1000, 100, 0, 0.2, 0.0003, 0],
    [1000, 1000, 0, 0.36, 0.025, 1],
]


class OrbitTest(unittest.TestCase):
    def test_matches_java_orbits_and_reference_paths(self) -> None:
        with tempfile.TemporaryDirectory() as classes:
            subprocess.run(
                [
                    "javac",
                    "--release",
                    "25",
                    "-d",
                    classes,
                    *sorted((ROOT / "astro/galaxy").glob("*.java")),
                    *sorted((ROOT / "myutil").glob("*.java")),
                    ROOT / "tests/OrbitReference.java",
                ],
                check=True,
                timeout=30,
            )
            output = subprocess.check_output(
                [
                    "java",
                    "-Djava.awt.headless=true",
                    "--add-opens",
                    "java.base/java.lang=ALL-UNNAMED",
                    "-cp",
                    classes,
                    "astro.galaxy.OrbitReference",
                ],
                timeout=30,
                text=True,
            )
        models = [create(json.dumps(case)) for case in CASES]
        body_count = path_count = 0
        for line in output.splitlines():
            if line.startswith("PATH,"):
                _, case, body_id, index, x, y = line.split(",")
                point = models[int(case)].paths[int(body_id)][int(index)]
                self.assert_values(point, [x, y])
                path_count += 1
            elif line.startswith("BODY,"):
                _, case, step, index, *state, crossing = line.split(",")
                model = models[int(case)]
                with self.subTest(case=case, step=step, body=index):
                    while model.steps < int(step):
                        model.advance(min(int(step) - model.steps, 2000))
                    body = model.bodies[int(index)]
                    self.assert_values(
                        (
                            *body.position,
                            *body.velocity,
                            *body.acceleration,
                            body.radius,
                            model.elapsed,
                        ),
                        state,
                    )
                    self.assertEqual(model.crossed and index == "2", crossing == "true")
                body_count += 1
        self.assertEqual((body_count, path_count), (75, 1200))
        self.assertTrue(models[3].crossed)

    def assert_values(self, actual: tuple[float, ...], expected: list[str]) -> None:
        for value, reference in zip(actual, expected, strict=True):
            self.assertTrue(
                math.isclose(value, float(reference), rel_tol=2e-10, abs_tol=2e-10),
                f"got {value} from Python, expected {reference} from Java",
            )

    def test_seeded_kicks_start_on_step_10000(self) -> None:
        with_kicks = create(json.dumps(CASES[0]))
        without_kicks = create(json.dumps(CASES[0][:-1] + [0]))
        for model in (with_kicks, without_kicks):
            for batch in (2000, 2000, 2000, 2000, 1999):
                model.advance(batch)
        self.assertEqual(with_kicks.frame(), without_kicks.frame())
        with_kicks.advance(1)
        without_kicks.advance(1)
        self.assertNotEqual(
            with_kicks.bodies[1].velocity, without_kicks.bodies[1].velocity
        )

    def test_input_ranges(self) -> None:
        for invalid in (
            "[0,0,0,0,0.001,1]",
            "[1,-1,1,0,0.001,0]",
            "[1,1,1,1,0.001,0]",
            "[1,1,1,0,1e309,0]",
            "[1,1,1,0,0.001,2]",
        ):
            with self.subTest(invalid=invalid), self.assertRaises(ValueError):
                create(invalid)
