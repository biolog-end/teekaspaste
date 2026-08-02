# Changelog

All notable changes to TeekasPaste are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## 0.1.3

- Added `/ts read raw` (and `/ts r raw`) to export patterns as their starting
  direction and raw turn-angle signature.

### Fixed

- Corrected the TeekasPaste copyright in `LICENSE` and preserved the required
  third-party attribution.
- Fixed `/teekaspaste` parsing for empty strings, escaped quotes, backslashes,
  and multiline string contents.
- Fixed TeekasPaste `.hexpattern` parsing for outer list wrappers, nested lists,
  vectors, single-word pattern names, and per-world patterns.
- Made the TeekasPaste `.hexpattern` export use an explicit outer list so it can
  round-trip through clipboard editors without changing the spell structure.
- Restricted Forge metadata to the actual Minecraft target, 1.20.1.
- Removed accidental absolute IDE paths, generated build logs, and missing EOF
  newlines from the repository.
- Renamed inherited parser, template, documentation, and translation branding
  to TeekasPaste.
- Fixed great spells entered by name so they use the pattern generated for the
  active world instead of a registry prototype.

### Removed

- Removed template-generated data tags that referenced a nonexistent pattern
  and could empty important action tags at runtime.
- Removed placeholder configuration options and the unused configuration screen.

Sorry for the delay; I was busy with university exams. Thanks for using
TeekasPaste and reporting these issues!

## 0.1.0

### Added

- Initial version.
