# Photon FX / code-model generators

Run from this folder with Python 3 + Pillow. Output paths are absolute to the repo.

- `effects.py` — builds the ability effects in `assets/lotmcraft/fx/` via `fxlib.py` (clones template
  emitters from shipped .fx files and sets fields; time in ticks, speeds in blocks/second).
- `tex.py`, `tex2.py` — paint the FX sprites in `assets/lotmcraft/textures/fx/`.
- `gate_model.py` + `gen_gate_java.py` — Underworld Gate model: writes the texture/glow map and
  `gate_parts.txt`/`gate_fields.txt`, then `gen_gate_java.py` fills `GateModel.java.tpl` into `UnderworldGateModel.java`.
- `door_model.py` — Traveler's Door texture/glow/portal; fill `DoorModel.java.tpl` the same way.
- `preview.py` — quick software render of a code model for checking silhouettes.
- `raven_model.py` — Fire Raven model/texture; fill `RavenModel.java.tpl` the same way.
- `effects2.py` (uses `effects_base.py`) — water bolt/wall, black flame, sequence-coloured raven trails and fire walls
  (`*_<variant>` per PriestFlameVariants), mythical form transformation per pathway.
- `tex3.py` — water curtain sprite and the insanity overlay textures (`textures/gui/insanity/`).
- `raven_variants.py` — fire raven texture set per flame variant.
