# Cute Desktop Notepad Walkthrough

We have built a fully featured, native Windows desktop Notepad application using **Java 21**, **JavaFX 21**, **Maven**, **Java NIO**, and custom **CSS variables** to match a cute pastel theme.

---

## 🎨 Cute Pastel Design System

The layout features the requested design tokens implemented programmatically and styled using custom classes in `theme.css`:
- **Light Theme Colors**:
  - Primary Background: `#8EDFE6` (Pastel Cyan)
  - Title Bar Background: `#F46AB8` (Pastel Pink)
  - Border/Outlines: `#8B5CF6` (Purple)
  - Text Fill: `#2D3748` (Dark Gray)
- **Dark Theme (Pastel Dark)**:
  - Cyan background: `#1A3038`
  - Pink title bar: `#6E2D53`
  - Outline border: `#5B3BB5`
  - Editor background: `#15191C` (keeps the pastel-accented dark theme layout clean)
- **Components & Borders**:
  - Outlines: Purple `3px` solid outlines on the window pane, editor area, and sliding drawer.
  - Rounded Corners: Window pane borders and buttons use rounded corners (`16px` and `10px`).
  - Button Micro-animations: Smooth scale-up transitions on hover (`1.05x`) and scale-down on click (`0.95x`) with pastel glows.

---

## 🧱 Key Components & Layout

1. **Custom Title Bar (`CustomTitleBar.java`)**
   - Implemented as an undecorated stage (`StageStyle.TRANSPARENT`) to support custom rounded window corners and shadows.
   - Houses a cute emoji logo (`📒`), file name, unsaved changes indicator (`•`), and window action buttons:
     - **Minimize (─)**: Iconifies the window.
     - **Maximize (▢ / ⧉)**: Toggles fullscreen/maximized state.
     - **Close (✕)**: Queries the controller to check for unsaved changes before exiting.
   - Fully draggable to move the window. Double-clicking the title bar toggles maximization.

2. **Search & Toolbar Row**
   - Full-width row containing the **Live Search Bar** (filters notes live and pops open the file drawer) alongside cute rounded buttons: `New`, `Open`, `Save`, `Theme`, and `Push Pin` (Always-On-Top toggle).

3. **Sliding File Drawer (`FileDrawer.java`)**
   - A sliding navigation overlay on the left that lists all notes inside `Downloads/Notes/`.
   - Slides in and out using a smooth JavaFX `TranslateTransition`.
   - Excludes settings/history files.
   - Right-click context menu and action buttons to **Rename** or **Delete** notes with confirmation dialogs.

4. **Editor Area (`EditorArea.java`)**
   - High-contrast, customizable writing pane with line numbers.
   - Caret position updates automatically and highlights the active line number in pink.
   - Handles file **Drag & Drop** (dropping a `.txt` file automatically loads it into the editor).
   - **Floating Find & Replace Dialog**: Slides down from the top right, allowing users to find text, find next, and replace instances.

5. **Status Bar (`StatusBar.java`)**
   - Dark pink bottom pane showing: file name, autosave status (`Saving...`, `Saved`, `Idle`), word count, character count, lines count, and current cursor position (`Ln X, Col Y`).

---

## 🛠️ Verification & Run Instructions

To test the application locally, run:

```bash
# Compile the project
mvn clean compile

# Launch the JavaFX Application
mvn javafx:run
```

---

## ⌨️ Implemented Keyboard Shortcuts

| Shortcut | Action |
| :--- | :--- |
| **Ctrl + N** | Creates a new `Untitled.txt` in `Downloads/Notes/` |
| **Ctrl + O** | Toggles the sliding Note Drawer open/closed |
| **Ctrl + S** | Saves the active note |
| **Ctrl + Shift + S** | Saves the note with a custom name inside `Downloads/Notes/` |
| **Ctrl + F / Ctrl + H** | Opens/closes the floating Find & Replace panel |
| **Ctrl + Z** | Undo last edit |
| **Ctrl + Y** | Redo last edit |
| **Ctrl + A** | Select all text |
| **Ctrl + D** | Duplicate the current line |
| **Ctrl + /** | Comments/uncomments the current line (prepends `// `) |
| **Ctrl + G** | Open "Go To Line" navigation dialog |
| **Ctrl + Wheel Up / '='** | Zoom in (increase font size) |
| **Ctrl + Wheel Down / '-'** | Zoom out (decrease font size) |
| **F11** | Toggle fullscreen mode |
