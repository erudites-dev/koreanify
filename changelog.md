### Requirements
- Java 25
- Minecraft 26.1-26.2
- Fabric loader 0.19.5
- NeoForge 26.1-26.2

### Changes (0.1.13)
- Added an option to also match tooltip description lines in the creative inventory and recipe book search (off by default)
- Added the missing Sodium option for reading hangul typed with the ime on as latin (ㅏㄷ데 → keep)
- Changed the creative inventory and recipe book korean search to run inside the vanilla search tree, so korean matches keep the vanilla result order
- Improved korean search speed
- Fixed multi-line text boxes jumping to the end and losing the selection while composing
- Fixed search filters keeping results for the composing text after it no longer fit the length limit
- Fixed a category set to null in the config file being restored as a duplicate block
