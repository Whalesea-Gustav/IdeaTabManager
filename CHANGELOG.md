# Changelog

All notable changes to this project are documented in this file.

## [Unreleased]

### Added

- Auto-Group Open Tabs by Module: classifies currently open editor tabs by their IntelliJ/Rider module and creates or refreshes one Tab Group per module, with a deterministic color and an "Other Files" bucket for unassigned files.
- Optional Auto-Sync Groups with Modules mode: keeps module groups updated as tabs open or close; the setting is persisted in `workspace.xml` and never modifies user-owned groups.
- Both features are available from the Tab Groups Tool Window toolbar and the Tools menu, with English and Simplified Chinese labels.

## [0.3.3] - 2026-09-08

### Added

- Change Color opens a picker with live preview, RGB spinners, hex input, and the original named color swatches.
- Custom group colors persist as `#RRGGBB` in workspace.xml; built-in named colors remain valid.

## [0.3.2] - 2026-09-08

### Added

- Registered the batch-add submenu on the navigation bar file/folder context menu used by all IntelliJ Platform IDEs.
- Declared the `lang` module dependency so Project View and Navbar popup groups are present on IDEA, CLion, PyCharm, WebStorm, and similar IDEs.

### Changed

- Moved the Project View entry next to the Version Control group, matching the TortoiseSVN plugin placement.

### Fixed

- Project-tree Tab Groups menu now uses a 16×16 action icon so the icon column lines up with other context-menu items.
- More Groups lists each tab group as its own row instead of showing a Java string-array identity.

## [0.3.1] - 2026-09-07

### Added

- Project View and Rider Solution Explorer can batch-add the current file or folder selection to a Tab Group, expanding folders recursively.
- The project-tree submenu can create a new group from the selection when no groups exist yet.
- Large selections ask for confirmation; VCS/build directories and binary files are skipped.

### Changed

- Rider hides the Project View Tab Groups entry so Solution Explorer is the single file-tree menu, matching the TortoiseSVN plugin's registration.

## [0.3.0] - 2026-08-11

### Added

- Added Simplified Chinese localization for the Tab Groups UI, including Tool Window controls, menus, dialogs, notifications, color labels, and context-menu actions.
- The plugin now follows the JetBrains IDE UI language through `DynamicBundle`; Chinese is loaded for `zh_CN` and other locales fall back to English.

### Changed

- Moved user-facing plugin text into paired English and Simplified Chinese resource bundles, with automated validation that keys and message parameters stay aligned.

## [0.2.11] - 2026-08-11

### Added

- Added Group Header buttons for adding the currently active editor file or choosing multiple currently open files.
- Excluded files already in the target Group from the multi-select dialog while preserving the collapsible folder-based file tree.

### Fixed

- Enforced URL-based de-duplication before adding files to a Group, including the new Header shortcuts.

## [0.2.10] - 2026-08-11

### Changed

- Added a per-Group adjustment switch after the note so file reorder handles and remove buttons are shown only when needed.
- Hidden the empty `Add note` placeholder while keeping note editing available through the existing header interactions.
- Kept file-row controls in natural order without forcing delete buttons into a shared right-aligned column.

## [0.2.9] - 2026-08-11

### Added

- Added Undo for Group creation, Group opening, and external-tab closing actions.
- Added folder-based, collapsible selection when saving open tabs or adding open tabs to a Group.
- Added Group-level and member-level drag handles for persistent ordering.
- Added a member remove button that removes a file from a Group without closing its editor tab.
- Added `Open Group Tabs and Close Others…` for opening a Group and reviewing other tabs in one workflow.

### Changed

- Replaced the deprecated color-choice dialog API with a custom choice dialog.
- Replaced automatic external-tab cleanup with explicit review and clearly marked unsafe cleanup actions.
- Removed the internal pinned-tab API usage; modified tabs remain protected, while native pinned state is explicitly treated as unknown.
- Improved member rows to show the file name, actions, and path together without forcing action buttons into a shared right edge.
- Undo now covers Group content and metadata changes; Group and member reorder operations remain excluded by design.

### Fixed

- Removed the internal and deprecated IntelliJ Platform API usages reported by Marketplace compatibility checks.
- Organized the `Choose Other Tabs to Close…` file list into a collapsible folder tree.

## [0.2.8] - 2026-08-10

### Fixed

- Fixed the Group Header color marker expanding across the row and pushing the title, file count, and note out of place.

## [0.2.7] - 2026-08-10

### Changed

- Made the Group Header file count a compact, muted `num={count}` label so the editable group title remains the primary visual element.

## [0.2.6] - 2026-08-07

### Fixed

- Aligned the test runtime with JUnit 5.13.4 so Rider 2026.2's JUnit session listener can start on GitHub Actions.

## [0.2.5] - 2026-08-07

### Fixed

- Kept Group Header titles and notes adjacent with a compact 4dp gap instead of allowing the title's layout slot to push the note to the far edge of the Tool Window.

## [0.2.4] - 2026-08-07

### Changed

- Redesigned the Tool Window and plugin icons around a three-tab editor surface with a shared group rail, making the multi-tab management purpose legible at compact sizes.

### Added

- Approval-gated GitHub Actions workflows for tag-based GitHub Releases and JetBrains Marketplace publishing, with Java 25 release builds and `default` / `eap` channel support.

### Fixed

- GitHub Actions now marks the Gradle Wrapper executable after checkout, preventing Linux runners from failing with `./gradlew: Permission denied` when the repository is edited on Windows.

## [0.2.3] - 2026-08-07

### Fixed

- Reworked Group Header reordering to use direct pointer tracking inside the plugin-owned Tool Window instead of Swing cross-component drop routing, which could fail in embedded IDE Tool Windows.
- The blue before/after insertion indicator and the persisted drop position now use the same Group-panel coordinate system; reordering to the end of the list is covered by a unit test.

## [0.2.2] - 2026-08-07

### Added

- `Add Open Tabs…` in the group Header menu for directly multi-selecting current editor tabs into that group.
- A six-dot Header grip for persistent Tab Group drag-reordering, including a visible before/after insertion line.
- Cached Tortoise client discovery, Group commit classification, and working-copy roots to keep Group context menus responsive.
- Replaced the oversized system move pointer over the Group reorder grip with a compact custom four-way drag cursor.

### Changed

- Reduced the Header note's minimum left inset to tighten title/note spacing.

## [0.2.1] - 2026-08-07

### Changed

- Replaced the always-visible Open Tabs checkbox list with a compact `Save Selected Tabs` toolbar workflow.
- `Save Selected Tabs` now opens a modal multi-select list of currently open files, defaults to the active file, and provides `Select All` and `Clear` controls.
- The selection dialog keeps both subset workflows: create a new group or add the selected files to an existing group.
- Changed group headers to show title and note side by side, keeping the header more compact for scanning.

## [0.2.0] - 2026-08-07

### Added

- Persistent, named, randomly colored Tab Groups stored in project-local `workspace.xml`.
- Non-destructive group restore with active-file and caret recovery, plus missing-file notifications.
- `Tab Groups` Tool Window controls, editor-context actions, collapsible headers, color editing, notes, and F2 inline title/note editing.
- Open Tabs multi-select workflows, Project View multi-file add actions, recent-group shortcuts, and group-level multi-file chooser.
- `Focus Group`, which closes only clean, non-pinned tabs outside the target group and preserves modified or pinned files.
- Group-header commands to open TortoiseSVN or TortoiseGit Commit for detected local working-copy files.
- Safe mixed-repository behavior: commit choices are separated by VCS type and working-copy root.
- UTF-16LE, no-BOM, LF-only validation for TortoiseSVN multi-file path files; TortoiseGit's documented `*`-delimited `/path:` invocation.

### Changed

- Updated the plugin description and Marketplace What’s New content to reflect the usable Tab Group workflow.

## [0.1.0]

### Added

- Initial IntelliJ Platform Kotlin plugin scaffold targeting Rider 2026.2 / build 262.
