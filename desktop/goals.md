# High-level goals

* simple desktop app using JavaFX
* integrate the ddon extractor library / APIs
* support viewing various DDON client resource files in a GUI
  * show file meta information
  * show resource meta information
  * show deserialized JSON
* support editing various DDON client resource files in a GUI
  * support editing and validating deserialized JSON
  * support storing serialized binary format
  * support backing up original resource file
* support special visualization features
  * ability to view map files via DDS

# Features / DONE

* Feature 1: Root folder — open & recognize DDON client root folder
* Feature 2: File tree — visualize folders and files with async loading, toast notifications
* Feature 3: Search — async glob-style file search with pre-built index, cancellation, match count
* Feature 4: File meta — collapsible metadata panel with async SHA-256/header, copy/open actions

# Features / TODO

## File interactions

### Feature 1: Root folder
* [x] Ability to open & recognize the DDON client root folder
  * [x] Via task menu bar: File -> Open Folder (Ctrl+O)
  * [x] Via drag-and-drop of a folder with a path like "D:\DDON_03040008\nativePC"
  * [x] Validation that it is the "correct" root folder by checking the presence of the "nativePC" directory
  * [x] Validation that the "nativePC" directory contains a "rom" subdirectory
  * [x] Accepts both root folder and nativePC folder directly (auto-resolves)
  * [x] Welcome pane with drag-and-drop hint shown when no folder is loaded
  * [x] Status bar shows current folder path
  * [x] Toolbar shows current folder path
  * [x] File -> Close Folder resets to welcome pane
  * [x] Error dialog shown for invalid folders

### Feature 2: File tree
* [x] Visualizing the folders and files as a tree view
  * [x] Files that can not be deserialized are greyed out but visible
  * [x] Tree is loaded asynchronously with loading indicator
  * [x] Toast notification on successful load or scan failure
  * [x] Directories sorted before files, both alphabetically
  * [x] Root and first-level directories expanded by default
  * [x] Close Folder resets tree to empty state

### Feature 3: Search
* [x] Search bar to search for specific files or folders
  * [x] After typing in 3 significant characters (excluding wildcards), fuzzy glob match
  * [x] Glob-style wildcards (`*`) as placeholders for any character sequence
  * [x] Case-insensitive matching
  * [x] Validation error shown when query has fewer than 3 significant characters
  * [x] Match count displayed (e.g. "42 / 1200 files")
  * [x] "No matches found" feedback when filter yields empty results
  * [x] Search runs asynchronously via JavaFX Task — does not block the GUI
  * [x] Pre-built sorted file name index for fast search on large trees (100k+ files)
  * [x] Previous search task cancelled automatically on new input
  * [x] Filtered tree auto-expands all directories to reveal matched files
  * [x] Clearing the search field restores the full unfiltered tree
  * [x] Search state resets when closing or opening a new folder
  * [x] Progress bar shows file counter (processed / total) during tree scan

### Feature 4: Show meta information for selected file

* [x] Use deserialization features to show simple meta information about a file
  * [x] Show file name and file path
  * [x] Provide clickable interactive buttons to copy file path and open parent folder in explorer
  * [x] Show file size in human-readable format (e.g. "14.2 KB (14,560 bytes)")
  * [x] Show file extension
  * [x] Show MT Framework resource class name for recognized extensions (e.g. `rTexture`)
  * [x] Show JamCRC of the resource class name (hex, e.g. `0x73850D05`)
  * [x] Parse and show file header magic string and version number (async)
  * [x] Compute and show SHA-256 digest (async, with "Computing…" placeholder)
  * [x] Provide clickable interactive button to copy SHA-256 value
  * [x] Collapsible accordion panel — expanded by default, hideable by user
  * [x] Quick metadata displayed instantly; expensive fields computed on background thread
  * [x] Previous meta task cancelled on rapid file selection changes
  * [x] Detail pane cleared when folder is closed or directory is selected
  * [x] Future action buttons (Deserialize, Export JSON, Export Binary) present but disabled for layout stability

* Feature 5: ARC on-the-fly unpacking (future)
* Feature 6: View resource content — deserialize binary to JSON with season auto-detection

### Feature 5: ARC on-the-fly unpacking (future)
* [ ] Detect `.arc` files in the tree as packed archives
* [ ] Offer the user an option to asynchronously unpack archive files on the fly
* [ ] Show per-node loading indicators while unpacking is in progress
* [ ] Expand the tree with extracted contents once unpacking completes
* [ ] Distinguish between already-extracted directories and packed `.arc` files in the tree UI

### Feature 6: View resource content
* [x] "View Content" button (renamed from "Deserialize" for user-friendliness) in the action bar
  * [x] Enabled only for files with a recognized resource extension
  * [x] Triggers async deserialization on background thread via `ResourceViewTask`
* [x] Double-click on a recognized file in the tree triggers "View Content"
* [x] Season auto-detection via `dlinfo/versionlist` (supports S1/S2/S3)
  * [x] `ClientResourceFileManager` cached per session, cleared on folder close
  * [x] Graceful fallback to Season 3 when versionlist is missing or malformed
* [x] Deserialized JSON displayed in a read-only, selectable, copiable `TextArea` (monospaced)
* [x] Resource content panel with header bar showing resource type name and season
* [x] "Copy JSON" icon button to copy full JSON to clipboard
* [x] Loading indicator while deserialization is in progress
* [x] Error message displayed in content panel when deserialization fails
* [x] Toast notification on deserialization failure
* [x] "No deserializer available" message for unrecognized file versions
* [x] Previous deserialization task cancelled on file selection change
* [x] Content panel cleared on selection change, hidden when no content is loaded
* [x] All deserialization runs on background `Task` — GUI never blocks

### Future TODO: JSON syntax highlighting
* [ ] Replace `TextArea` with [Gluon Rich Text Area](https://github.com/gluonhq/rich-text-area) for syntax-highlighted JSON
* [ ] Implement `JsonSyntaxDecorator` mapping JSON tokens (keys, strings, numbers, booleans, null, brackets) to styled text segments
* [ ] Add `com.gluonhq:rich-text-area` dependency to version catalog and `desktop/build.gradle`

### Feature 7: Export and save (future)
* [ ] Export deserialized data as JSON file
* [ ] Export as binary resource file
* [ ] Save changes back to the original file (with backup)
* [ ] Validation of edited JSON before saving

## Component-based modules (future)

### Resource Viewer module
A self-contained functional component for viewing deserialized DDON resources.
Split into sub-components:
* [ ] **resource-viewer/file-meta-panel** — displays file metadata (path, size, extension, file header version)
* [ ] **resource-viewer/resource-meta-panel** — displays resource metadata (season, type, deserialized fields)
* [ ] **resource-viewer/json-viewer** — read-only JSON tree view of deserialized resource data
* [ ] **resource-viewer/json-editor** — editable JSON view with validation (for editing feature)
* [ ] **resource-viewer/hex-viewer** — raw hex view of the original binary data
* [ ] **resource-viewer/diff-dialog** — side-by-side comparison of original vs edited resource

### Map Viewer module
A self-contained functional component for viewing DDON map data via DDS textures.
* [ ] **map-viewer/tile-renderer** — assembles map tiles from .arc/.tex files into a composited image
* [ ] **map-viewer/floor-selector** — floor/level toggle for multi-floor maps
* [ ] **map-viewer/overlay-panel** — point-of-interest overlays from rFieldMapData
