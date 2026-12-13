# Better Orbital Strike Cannon

Fabric mod by binhanngvn. Use the rod items or the `/betterorbitalstrike` command to call a strike.

## Installing 1.3.0

Download [better-orbital-strike-cannon-1.3.0-1.21.11-26.x.jar](https://github.com/binhanngvn/better-orbital-strike-cannon/releases/download/v1.3.0/better-orbital-strike-cannon-1.3.0-1.21.11-26.x.jar). Fabric Loader selects the matching nested mod automatically. The five versions below are supported. Future 26.x versions require explicit support. Install it with Fabric Loader 0.19.5 or later and the matching Fabric API on the client and server. Remove older copies of the mod first.

| Minecraft | Java runtime | Fabric API used to build |
| --- | --- | --- |
| 1.21.11 | 21+ | 0.141.6+1.21.11 |
| 26.1 | 25+ | 0.145.1+26.1 |
| 26.1.1 | 25+ | 0.145.4+26.1.1 |
| 26.1.2 | 25+ | 0.155.4+26.1.2 |
| 26.2 | 25+ | 0.157.0+26.2 |

## Strike changes

| Shot | Effect |
| --- | --- |
| Stab | Charges for 10 ticks (0.5 seconds at 20 TPS). The central shaft has four alternating side drops every two blocks. |
| Nuke | 856 TNT across a disk with a 50-block radius. |
| LawNuke | 2,553 TNT across a disk with a 96-block radius. |

Nuke and LawNuke start at 3.2 blocks per tick downward. Each TNT starts a 20-tick fuse on first ground contact. At 20 TPS that is one second. All drops start together, 70.5 blocks above the local solid surface. On flat ground they land at tick 24. Each ring has a random phase and each drop has radial and angular variation within its sector. Close pairs are allowed, with additional nearby drops resampled. Landed TNT stays in place. Earlier explosions cannot scatter the other drops.

The mod temporarily requests the affected chunks and waits up to 400 ticks for entity simulation. If the terrain is still unavailable, the whole strike is cancelled. A 100-tick fallback fuse handles drops that miss solid terrain. The radius describes the drop pattern. Actual craters vary with terrain and nearby explosions.

The rim, wave, dial and central reticle rotate in alternating directions from the first rendered frame. The opening slows toward touchdown. Nuke uses a cyan three-blade dial. LawNuke uses six amber petals and a graduated rim. A spinning reticle marks the target while distant terrain loads. Server ticks control the charge sequence and the Nuke Clear waves. The old LawNuke ring count mismatch is fixed.

Large strikes can still slow a server. Try them in a disposable world first.

## Building

Use JDK 25 for Gradle. Run `python universal.py` with Python 3.9+ from the repository root to build all five variants and create the universal JAR under `build/`.

To build just one variant, choose a Minecraft version from the table. The default is 26.2.

```sh
./gradlew build -Pmc=26.2
```

On Windows use `gradlew.bat build -Pmc=26.2`. The distributable is under `build/<version>/libs/`. Skip the sources JAR.
