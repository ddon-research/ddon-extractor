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

*

# Features / TODO

## File interactions

### Feature 1: Root folder
* [ ] Ability to open & recognize the DDON client root folder
  * [ ] Via task menu bar: File -> Open
  * [ ] Via drag-and-drop of a folder with a path like "D:\DDON_03040008\nativePC"
  * [ ] Validation that it is the "correct" root folder by checking the presence of the "nativePC" directory

### Feature 2: File tree
* [ ] Visualizing the folders and files as a tree view
  * [ ] Files that can not be deserialized are greyed out but visible

### Feature 3: Search
* [ ] Search bar to search for specific files or folders
  * [ ] after typing in 3 characters fuzzy match
