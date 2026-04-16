# TeekasPaste

**The Ultimate Import/Export & Automation Tool for Hex Casting!**

Tired of manually drawing complex spells block by block? Want to easily share your Hex Casting spells on Discord or save them in Notepad? **TeekasPaste** is a powerful quality-of-life addon for Hex Casting that allows you to seamlessly transfer spells between your system clipboard and the game, automatically build Magic Circles, instantly craft Artifacts, and much more!

---

### Key Features

* **Seamless Clipboard Import/Export:** Copy a spell text from anywhere (Discord, browser, text editor) and instantly turn it into a Focus, Artifact, or cast it!
* **Auto-Building Magic Circles:** Automatically generate 2D and 3D ritual circles (Slates) in the world from your clipboard with a single command.
* **Smart Parser:** Understands raw angles (`EAST qweasd`), translated pattern names (`Mind's Reflection`, `get_caster`), numbers (`5.5`), vectors `(1, 2, 3)`, booleans, and masks!
* **Multiple Formats:** Export spells in `pretty` (beautifully indented), `short` (compact, one-line), or `hexpattern` (HexDebug compatible) formats.
* **Personal Dictionary:** Save your favorite spells directly in the game to use them anytime without minimizing Minecraft.
* **Massive Addon Compatibility:** Natively parses and understands iotas from *MoreIotas*, *Hexal*, *Hexcellular*, *Hexpose*, *Oneironaut*, and *Ephemera*.

---

### Commands
*Base commands: `/teekaspaste`, `/ts`, or `/mg`.*

#### 📖 Reading Spells
* `/ts read` (or `/ts r`) — Reads the spell from the item in your main hand (Focus, Spellbook, etc.), copies it to your clipboard with beautiful indentation, and prints a short version in chat to prevent spam.
* `/ts read short` — Copies the spell as a compact, single-line string.
* `/ts read hexpattern` — Copies the spell in a format fully compatible with the **.hexpattern / HexDebug** tools (e.g., `Numerical Reflection: 5`, `Bookkeeper's Gambit: v-v`).

![Convert spell to text and write it to the notepad. gif](https://cdn.modrinth.com/data/cached_images/9f5cb81f6c88c9fcafa7e9c008c0dd6cd1147965.gif)

#### ✍️ Writing & Casting
*If `[name]` is provided, the spell is loaded from your Personal Dictionary. Otherwise, it is automatically read from your system clipboard.*
* `/ts focus [name]` (`/ts f`) — Gives you a new Focus containing the spell.
* `/ts artifact [name]` (`/ts a`) — Gives you a new Artifact containing the spell. **Automatically charges it with 640 Dust!**
* `/ts write [name]` (`/ts w`) — Writes the spell directly into the data-holder item in your hand (focus, artifact, ect.).
* `/ts cast [name]` (`/ts c`) — Instantly queues and casts the spell.

![Convert text to spell and from the notepad. gif](https://cdn.modrinth.com/data/cached_images/b3c6967136555f6f278e320b404c8ed246f5b09b.gif)

#### ⭕ Magic Circles (Ritual Auto-Builders)
* `/ts circle [name]` — Gives you a set of individual Slates in your inventory containing the spell patterns.
* `/ts circle_build <size> [name]` — Automatically builds a flat 2D Magic Circle of Slates on the ground around you. Leaves exactly one empty corner for your Impetus (Activator). If the `<size>` is too small, it will calculate the correct size automatically!
* `/ts circle_3d_build <n> <m> <h> [name]` — Builds an advanced 3D Magic Circle (a hollow cube of Slates) of the specified dimensions. Perfect for rituals that require constructing physical 3D objects inside them!

![Convert text to 3d spell circle, gif](https://cdn.modrinth.com/data/cached_images/1d9d2ce5ca4a769234bd8bacfc7b40e0fa810409.gif)

#### 📚 Personal Dictionary & Utilities
* `/ts add <name>` — Saves the spell currently in your clipboard to your personal dictionary.
* `/ts del <name>` — Removes a spell from your dictionary.
* `/ts doc` — Prints a quick syntax guide to chat and copies it to your clipboard.
* `/ts dump` — Copies a list of all registered patterns (in-game name -> code name) to your clipboard.

---

### Syntax Examples

You can write your spells using human-readable text. The parser is smart enough to understand commas, spaces, line breaks, and comments!

**Example (Short):**
```text
get_caster, num_5, blink
```

**Example (Pretty with nested lists and comments):**
```text
(
    get_caster,
    print             // prints caster to chat
)
eval
```

**Example (HexPattern compatibility):**
```text
Mind's Reflection
Compass' Purification
Numerical Reflection: 5
Bookkeeper's Gambit: v-
```