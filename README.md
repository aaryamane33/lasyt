# Shadow God: an add-on for the Awakened mod

Minecraft 1.21.11, NeoForge. It reworks Awakened's **Shadow** power and adds a toggleable **Shadow God form**.
This is version 0.1.0. It has not been compiled or tested in-game yet, so expect a few build errors on the first run (see "If the build fails").

## How to turn this into a mod (no software needed, just GitHub)

1. Create a **private** repository on GitHub. Private matters: Awakened is "All Rights Reserved".
2. Upload everything from this zip into it (drag the unzipped folder contents into the repo page).
3. Upload your `awakened-1.26.1-1.21.11.jar` into the `libs/` folder of the repo.
4. Open the **Actions** tab. The `build` workflow runs by itself (or press "Run workflow").
5. When it finishes with a green tick, open the run and download **shadowgod-mod** under Artifacts. Unzip it. The `.jar` inside is the add-on.
6. Put it in your `mods` folder next to the Awakened jar (server and clients).

## What it does

The add-on replaces Awakened's Shadow power (same id, so quests, data and visuals still work).

| Slot | Power | Notes |
|---|---|---|
| 1 | Sword | Awakened's own Shadow Blade with its day/night shape change. Costs no stamina. Right-click slash wave damage set to 10 hearts. |
| 2 | Black smoke flight | New. Fast flight with a smoke trail and a low stamina drain. Press again to land. |
| 3 | Dark ball | Awakened's own Orb. |
| 4 | Shadow pit | Awakened's own Devour effect: 3 hearts per second, 8 in full darkness, for 4 seconds. |
| 5 | Stellar Strike | Taken from the Star power. |

Powers unlock at the levels Awakened already uses (smoke flight at 3, Orb at 7, pit at 10, Stellar Strike at 11).
Squeeze and Meld left the five slots; Meld became a god power.

**God form** is available once power 5 is unlocked.
- Toggle it with the key **G**, or with the **Shadow God Form** toggle button in the Awakened power screen. Both flip the same switch.
- While on: black smoke, six wings, purple and black flame particles, and a small constant stamina drain. Powers 1 to 5 keep working.
- God power 1, **V**: black lightning on every enemy within 30 blocks (3 strikes each, 10 hearts per strike) plus many more strikes around you for about 5 seconds.
- God power 2, **B**: portal to your bed or the world spawn. You and anyone close can walk through. Press B again, turn the form off, or log out to close it.
- God power 3, **N**: Meld, moved over from the original Shadow kit.

All four keys can be rebound in Controls under "Shadow God".

## Fix in 0.1.1

The game crashed with `Duplicate power id: shadow`. The add-on now removes Awakened's original Shadow entry from the registry before registering its own. If the registry cannot be changed, it registers as `shadowgod` instead of crashing, and logs a warning.

## Known limits in 0.1.0

- Smoke flight does not pass through blocks yet. It needs a client-side change that I will add once this build works.
- Stellar Strike is **not recolored** yet. Its colors are set inside Awakened's own effects code, which needs a different approach (round 2).
- The Sword's slash range is still Awakened's own; only its damage was changed. The "disappears after 1 minute unused" rule is not added.
- Power numbers I had to assume are at the top of `ShadowPitAbility.java`, `SmokeFlightAbility.java` and `GodForm.java`. Tune them after trying it in-game.
- The god-form wings, flames and portal are particle effects. They are not guaranteed to match the quality of Awakened's own effects.
- The god form is switched off when you log out or restart the server.

## If the build fails

Open the failed run in the Actions tab, click the **build** step, and copy the red error lines
(the lines that contain `error:` and a file name). Send them to me and I will fix them. Projects like this usually need a few rounds.
