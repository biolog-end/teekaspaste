# TeekasPaste

TeekasPaste is a clipboard import/export and spell automation mod. It can turn text into spells, copy spells back to text, build magic circles, create spell items, and keep a personal in-game dictionary.

The current source tree targets Minecraft 1.20.1 and builds separate Fabric and Forge jars.

## Features

- Import spells from the system clipboard.
- Export spells in readable, compact, raw, or TeekasPaste `.hexpattern` form.
- Create Foci and Artifacts, write to supported items, or queue a cast.
- Build flat and three-dimensional slate circles.
- Save and reuse named spells in a personal dictionary.
- Preserve supported registered iota types when their defining provider is installed.

## Commands

Base commands: `/teekaspaste`, `/ts`, and `/mg`.

- `/ts read` or `/ts r` — copy the spell in the main-hand item using readable formatting.
- `/ts read short` — copy compact, single-line TeekasPaste code.
- `/ts read hexpattern` — copy the TeekasPaste line-based `.hexpattern` format.
- `/ts read raw` — copy every pattern as its starting direction and raw turn angles.
- `/ts focus [name]` or `/ts f [name]` — create a Focus from the clipboard or a dictionary entry.
- `/ts artifact [name]` or `/ts a [name]` — create a charged Artifact.
- `/ts write [name]` or `/ts w [name]` — write the spell to the supported item in the main hand.
- `/ts cast [name]` or `/ts c [name]` — queue the spell for casting.
- `/ts circle [name]` — create individual patterned Slates.
- `/ts circle_build <size>` — build a flat slate circle.
- `/ts circle_3d_build <n> <m> <h>` — build a three-dimensional slate path.
- `/ts add <name>` and `/ts del <name>` — manage the personal dictionary.
- `/ts doc` — print this syntax summary in game and copy it to the clipboard.
- `/ts dump` — copy all registered pattern names and code identifiers.

## Syntax

### Compact TeekasPaste syntax

Separate values with commas, spaces, or line breaks.

```text
get_caster, num_5, blink
```

Patterns may be written as a registered code name such as `get_caster`, as a namespaced identifier such as `namespace:pattern_id`, or as raw angles such as `_qweasd`. The explicit direction form `EAST qweasd` is accepted by the line-based format.

- Number iota: `5`, `-2.5`, or `1e3`
- Numerical Reflection pattern: `num_5`
- Vector in compact syntax: `vec_1_2_3`
- Boolean and null values: `True`, `False`, `Null`
- Mask pattern: `mask_v-v`
- Nested list: `[get_caster, 5, [True, Null]]`
- String: `"hello"`, `"line one\nline two"`, or `"quote: \"yes\""`
- Comments: `// line comment` or `/* block comment */`

String iotas are accepted when the installed game setup provides the registered string iota type. Empty strings and escaped quotes are supported.

The symbols `(` and `)` are aliases for the Introspection and Retrospection patterns. They are not list delimiters; use square brackets for literal nested lists.

### TeekasPaste `.hexpattern` syntax

This form places one iota on each line and accepts translated pattern names, numbers, vectors, constants, masks, raw directions, strings, and nested square-bracket lists.

```text
[
    Mind's Reflection
    Compass' Purification
    Numerical Reflection: 5
    Bookkeeper's Gambit: v-
    (1, 2, 3)
    [True, "hello"]
]
```

The outer square brackets are optional. When present, TeekasPaste treats them as the spell container instead of inserting an extra nested list. This allows clipboard exports that wrap the whole spell in `[` and `]` to be pasted directly.

The compact format is intended for hand-written TeekasPaste code and stable registry identifiers. The `.hexpattern` format is intended for readable clipboard exchange and therefore accepts localized display names and one-iota-per-line layout.

### Raw pattern export

`/ts read raw` writes every pattern as `START_DIRECTION angles`, for example
`EAST qweasd`. Lists and non-pattern iotas remain in TeekasPaste syntax, so the
export can be pasted back into a TeekasPaste command without losing the starting
direction.

## Building

Run the release build from the repository root:

```powershell
$env:RELEASE='true'
.\gradlew.bat :fabric:build :forge:build --no-daemon --console=plain
```

The release jars are written to `fabric/build/libs` and `forge/build/libs`.
