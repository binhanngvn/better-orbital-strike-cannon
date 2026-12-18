"""Build the five Fabric variants and bundle them using Fabric nested JAR resolution."""
import argparse
import json
import os
from pathlib import Path
import subprocess
from zipfile import ZIP_DEFLATED, ZipFile

ROOT = Path(__file__).resolve().parent
TARGETS = ("1.21.11", "26.1", "26.1.1", "26.1.2", "26.2")
MOD = "betterorbitalstrike"
VERSION = "1.3.0"


def package(build):
    variants = {}
    for mc in TARGETS:
        if build:
            wrapper = [str(ROOT / "gradlew.bat")] if os.name == "nt" else ["sh", "./gradlew"]
            subprocess.run([*wrapper, "build", f"-Pmc={mc}"], cwd=ROOT, check=True)
        path = ROOT / "build" / mc / "libs" / f"better-orbital-strike-cannon-{VERSION}+{mc}.jar"
        with ZipFile(path) as archive:
            meta = json.loads(archive.read("fabric.mod.json"))
            if (archive.testzip() or meta["id"] != MOD or meta["depends"]["minecraft"] != mc
                    or meta["version"] != f"{VERSION}+{mc}"):
                raise ValueError(f"Incorrect variant for Minecraft {mc}")
        variants[f"META-INF/jars/strike-{mc}.jar"] = path

    manifest = {
        "schemaVersion": 1,
        "id": MOD + "_bundle",
        "version": VERSION,
        "name": "Better Orbital Strike Cannon (Universal, DEMO)",
        "authors": ["binhanngvn"],
        "license": "MIT",
        "custom": {"modmenu": {"badges": ["library"]}},
        "jars": [{"file": name} for name in variants],
        "depends": {
            "minecraft": TARGETS,
            "fabricloader": meta["depends"]["fabricloader"],
            "fabric-api": "*",
            MOD: f"={VERSION}",
        },
    }
    output = ROOT / "build" / f"better-orbital-strike-cannon-{VERSION}-DEMO-1.21.11-26.x.jar"
    with ZipFile(output, "w", ZIP_DEFLATED) as archive:
        archive.writestr("fabric.mod.json", json.dumps(manifest, indent=2))
        archive.write(ROOT / "LICENSE", "LICENSE")
        for name, path in variants.items():
            archive.write(path, name)
    print(output)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--skip-build", action="store_true", help="Package existing Gradle builds")
    package(not parser.parse_args().skip_build)
