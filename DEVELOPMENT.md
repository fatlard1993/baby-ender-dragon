# Development

## Building

```
./gradlew build
```

or, from anywhere in the suite, `mc-build baby-ender-dragon`. Compiles against Pandorical's working tree as a subproject.

## Installing

Server-side. Drop the jar in the server's `mods/` alongside Pandorical. Players need Pandorical, which draws the hatchlings.

## How it works

**The egg.** `FallingBlockMixin` injects at the head of `FallingBlock.tick`, which the game schedules for a dragon egg whenever it is placed and whenever a neighbour changes (it is checking whether to fall). For a dragon egg it calls `Incubation.consider`, which starts the egg warming if any of its six faces touches lava. `Incubation` is per-level `SavedData`: egg position to ticks warm. Every second it walks the eggs in entity-ticking chunks: an egg gone or out of lava is dropped; any other gains a second, puffs portal particles (more as it warms) and cracks at each quarter of `HATCH_TICKS`; one that reaches it is replaced with air and a tamed `BABY` hatchling, owned by the nearest player within 16 blocks.

**More eggs.** The game sets an egg on the exit portal for the first dragon only. `EnderDragonFightMixin` sets one for every later kill, in `setDragonKilled` once the portal is built so the portal cannot build over it. A dragon outside the End's fight (a grown hatchling, one summoned) has no portal to leave one on; `EnderDragonMixin` places it on the ground beneath the dragon as it finishes dying, or drops it as an item where there is no room.

**The stages.** `Stage` is the ladder: hitbox, health, bite, speed, minutes in the stage, whether and how it carries a rider, and its voice's pitch. Each stage is its own entity type (`Hatchlings`), registered with Pandorical as an own-body entity: the client runs a generic mob and draws it from `pandorical/entity_models/<stage>.json`, with `animations/<stage>_{idle,moving,attack}.json`. `Hatchling.aiStep` counts ticks in the stage unless a golden dandelion has locked it (vanilla's `AgeableMob.setAgeLocked` helpers, as Baby Creepers uses them), and `growUp` converts it to the next stage's type, carrying owner, sitting and saddle; past `YOUNG_ADULT` it converts into its breed's adult, for the ender dragon a vanilla `EnderDragon` with its fight origin set where it stood. A stage waits for room before growing.

**Breeds.** `Breed` is which dragon a hatchling is: its egg, its skin, what it grows into, and what is done to that adult before it joins the world. The ender dragon is the first. Another mod adds its own through the `baby-ender-dragon` entrypoint and `api/DragonBreeds`, asked once as this mod initialises, so neither mod needs the other installed. A hatchling keeps its breed as an id, through growing and in its save; the ender dragon's is left out of the save, which is therefore the same as before breeds, and one with none is an ender dragon. A breed whose mod is not installed is kept as it was read, and waits at `YOUNG_ADULT`. The stage's entity type is the same for every breed, registered with the ender dragon's skin, so another breed's skin goes on with `PandoricalApi.entityModels()` over a model that only adds: the breed's own parts for the stage, if its mod ships `hatchling/<breed>/<stage>` (`DragonBreeds.shape`), or nothing at all (`own_shape.json`). That leaves entity overlays to the saddle, and a Pandorical older than 15.62 draws the plain shape in the right skin.

**Riding.** The rider's client has no `Hatchling` class, only Pandorical's stand-in, so it cannot simulate the vehicle. `Hatchling` names no controlling passenger, which keeps the position the server's, and `travel` steers it from `ServerPlayer.getLastClientInput()` and the rider's rotation. `updateControlFlags` takes its movement goals off it while it is ridden. A flying stage leaves the ground on jump and moves along the rider's look with some inertia (`FLY_RESPONSE`); it lands when it touches ground without jump held. Until it is `broken`, a mount ignores the keys for a wild ride of two to four seconds (`buck`), then breaks in with a chance of `temper` out of 100 or throws the rider and gains `TEMPER_PER_THROW`, so the first ride always throws and the fifth never does; both carry through growing up and are saved. Ridden stages are tracked every tick (`updateInterval(1)`) so the rider sees it move smoothly.

## The models

`generate_models.py` writes every model and animation. Each model is the ender dragon's own cubes and UVs, from the game's `EnderDragonModel`, posed standing rather than flying and drawn with the vanilla dragon skin, which every client already has. Per stage it varies the head's size, the neck and tail's length in segments, the legs' length, the wings' size and pose (raised, folded or spread), and how fast the legs cycle. The two stages that take a saddle have no middle plate on the back, where the seat goes. The legs are solved so both pairs of feet meet the ground, and one scale on the root part brings the back to the top of the stage's hitbox, where a rider sits.

Change the script, not the JSON, and run it again:

```
python3 generate_models.py
```

`generate_icon.py` writes the icon from the vanilla dragon egg and lava textures.

`generate_saddle.py` writes `textures/entity/saddle.png`: a saddle painted where the body cube's faces sit on the dragon skin, in the vanilla saddle's leather colours. A saddled hatchling has it set as a Pandorical entity overlay (`Hatchling.showSaddle`), drawn over its own model with the same UVs; every stage has the same body cube, so one texture fits all. Overlays are forgotten when an entity unloads, so the hatchling sets it again from its first tick after loading.

## Tests

```
mc-test --full baby-ender-dragon
```

- `EggsHatchInLava`: an egg beside lava warms and one on stone does not, lava poured in later counts, a warm egg hatches a baby owned by the player standing by, and an egg whose lava is taken away goes cold.
- `HatchlingsGrow`: each stage grows into the next, keeping its owner and saddle, a golden dandelion holds and releases it, and the young adult becomes the ender dragon over the spot where it grew.
- `HatchlingsBuck`: an unbroken mount's first ride throws its rider, and within five it is broken in and keeps them.
- `HatchlingsCarryRiders`: an unsaddled adolescent sits rather than carrying its owner, a saddled one walks where its rider faces, and a young adult takes off on jump and hangs in the air when let go. The keys are pressed on the test client, so the whole path from keyboard to server is used, and the client is checked to see itself carried.
- `DragonsLeaveEggs`: a dragon dying outside the fight leaves an egg on the ground beneath it, and a fight's first and second kills each set one on the portal.
- `BreedsStayTheirOwn`: a breed of the tests' own (gravel for an egg, a phantom for an adult) hatches, and is still itself through every stage with a save and a load at each, down to its own adult; the vanilla egg beside it still makes an ender dragon, saved as it always was; and a breed whose mod is away waits and is not forgotten.
- `HatchlingsAreDrawn`: every model reaches a client and builds, and every bone its animations move is one it has, which Pandorical would otherwise drop without a word. With `-Ppictures`, it leaves frames of all four stages in the run folder.
