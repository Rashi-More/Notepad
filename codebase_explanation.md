# 📒 Cute Pastel Notepad - Codebase Explanation

This document provides a comprehensive explanation of the architecture, components, and implementation details of the desktop Notepad application.

---

## 🏗️ Architectural Overview

The application is built using a clean **Model-View-Controller (MVC)** architecture. View components bind directly to properties in the **Model** for reactive updates, while the **Controller** orchestrates user events, interacts with **Services**, and manages application lifecycle.

```mermaid
graph TD
    %% Model-View-Controller Relationships
    subgraph MVC ["MVC Architecture"]
        Model[NotepadModel] <--> |Data Binding & Events| Views
        Controller -->|Updates State| Model
        Views -->|User Interaction| Controller
    end

    %% View Components
    subgraph Views ["View Layer (JavaFX)"]
        MainApp[Main.java]
        TitleBar[CustomTitleBar.java]
        Editor[EditorArea.java]
        Drawer[FileDrawer.java]
        Status[StatusBar.java]
    end

    %% Services
    subgraph Services ["Service Layer (Java NIO / Asynchronous)"]
        FileService[FileService.java]
        AutoSaveService[AutoSaveService.java]
    end

    %% Connections to Services
    Controller -->|Delegates Disk IO| FileService
    Controller -->|Controls Lifecycle| AutoSaveService
    AutoSaveService -->|Asynchronous Writes| FileService
    AutoSaveService -->|Updates Status| Model
```

---

## 📂 Codebase Structure & Components

The application is structured into four main packages:
1. `app`: Entry point and application setup.
2. `model`: Holds the state and reactive properties.
3. `service`: Business logic for file operations and auto-save.
4. `ui`: User interface components and styling.

Let's examine each file and its role in detail.

---

### 1. Application Entry Point (`app`)

#### 📄 [MainLauncher.java](file:///c:/Users/RUCHI%20MORE/Desktop/Notepad/src/main/java/app/MainLauncher.java)
- **Role**: Simple wrapper that launches the `Main` class.
- **Why it exists**: In JavaFX, starting a class that extends `javafx.application.Application` directly without modules can lead to classpath/module-path validation issues. Launching from a class without JavaFX inheritance bypasses this check.

#### 📄 [Main.java](file:///c:/Users/RUCHI%20MORE/Desktop/Notepad/src/main/java/app/Main.java)
- **Role**: Main JavaFX application start point.
- **Key Details**:
  - Initializes the `NotepadModel` and `NotepadController`.
  - Configures the primary stage to be undecorated and transparent (`StageStyle.TRANSPARENT`) to allow custom rounded window corners and drop shadows.
  - Builds the overall structural layout using layouts (`VBox`, `HBox`, and `StackPane`).
  - Sets up live notes filtering via a Search text field.
  - Implements custom window resizing (`setupResizer`) by listening to mouse coordinates along the window edges (east, south, southeast).
  - Loads the custom theme stylesheet (`theme.css`).

---

### 2. The Model (`model`)

#### 📄 [NotepadModel.java](file:///c:/Users/RUCHI%20MORE/Desktop/Notepad/src/main/java/model/NotepadModel.java)
- **Role**: Central state holder.
- **Key Details**:
  - Uses JavaFX properties (`ObjectProperty`, `BooleanProperty`, `IntegerProperty`, `StringProperty`) to represent state variables. This allows UI components to "listen" or "bind" to changes, keeping the UI instantly updated without manual code loops.
  - **State variables tracked**:
    - `currentFile`: The file currently open (or `null` if unsaved).
    - `hasUnsavedChanges`: A boolean flag determining if the active text matches what is on disk.
    - **Metrics**: `wordCount`, `charCount`, `lineCount`, `cursorLine`, and `cursorColumn`.
    - **Preferences**: `fontFamily` (default: JetBrains Mono), `fontSize` (default: 14pt), `wordWrap` (default: true), `alwaysOnTop` (default: false), `themeMode` (default: "light"), `autoSaveEnabled` (default: true), and `autoSaveStatus` (default: "Idle").
    - **Files list**: `allNotes` (all files inside `Downloads/Notes/`) and `recentFiles` (history of opened notes, capped at 10).

---

### 3. Business & IO Services (`service`)

#### 📄 [FileService.java](file:///c:/Users/RUCHI%20MORE/Desktop/Notepad/src/main/java/service/FileService.java)
- **Role**: Direct interaction with the operating system's filesystem using **Java NIO (Non-blocking I/O)**.
- **Key Details**:
  - Automatically creates a dedicated workspace folder inside the user's home path: `Downloads/Notes/`.
  - **Core Methods**:
    - `listNotes()`: Lists all `.txt` files in `Downloads/Notes/`, excluding history lists and directories, sorted by last modified time.
    - `readFile(Path)` & `writeFile(Path, String)`: Uses Java NIO's fast `Files.readString` and `Files.writeString` methods.
    - `createUntitledNote()`: Safely creates sequential untitled notes (e.g., `Untitled.txt`, `Untitled (2).txt`) without overwriting existing files.
    - `renameNote(Path, String)`: Moves/renames files using `Files.move`.
    - `deleteNote(Path)`: Deletes files using `Files.deleteIfExists`.
    - `saveRecentFiles(List)` & `loadRecentFiles()`: Persists the paths of the last 10 edited files to a file named `recent_history.txt`.

#### 📄 [AutoSaveService.java](file:///c:/Users/RUCHI%20MORE/Desktop/Notepad/src/main/java/service/AutoSaveService.java)
- **Role**: Automatically saves the active note periodically to prevent data loss.
- **Key Details**:
  - Uses a JavaFX `Timeline` running a repeating 5-second check on the JavaFX Application Thread.
  - If a file is open, has changes, and auto-save is enabled, it fires a background save operation.
  - To prevent freezing or stuttering the UI during disk writes, it creates a JavaFX background `Task` running on a separate daemon thread.
  - Updates the model's auto-save status through transitions: `Saving...` ➔ `Saved` ➔ `Idle` (after 2 seconds).

---

### 4. User Interface Views (`ui`)

#### 📄 [CustomTitleBar.java](file:///c:/Users/RUCHI%20MORE/Desktop/Notepad/src/main/java/ui/CustomTitleBar.java)
- **Role**: A custom-designed window title bar.
- **Key Details**:
  - Since the native Windows title bar is disabled (to support custom styling), this HBox component implements title bar actions:
    - **Draggable Window**: Implements mouse event listeners (`setOnMousePressed` and `setOnMouseDragged`) to compute screen offsets and shift the window stage.
    - **Double Click**: Toggles between window maximization and normal state.
    - **Controls**: Custom stylized buttons for Minimize (`─`), Maximize (`▢` / `⧉`), and Close (`✕`). The close button initiates a confirm-close sequence through the controller.
    - **Reactive Title**: Listens to changes in the model's `currentFile` and `hasUnsavedChanges` properties. Automatically appends a cute bullet indicator (`•`) when there are unsaved edits (e.g., `MyNote.txt • - Pastel Notepad`).

#### 📄 [EditorArea.java](file:///c:/Users/RUCHI%20MORE/Desktop/Notepad/src/main/java/ui/EditorArea.java)
- **Role**: Custom writing pane.
- **Key Details**:
  - Wraps a standard JavaFX `TextArea` and adds custom features:
    - **Line-Number Gutter**: A custom `VBox` showing numbers. It dynamically listens to text height modifications to add/remove line numbers.
    - **Active Line Highlight**: When the user clicks or types, a caret listener calculates the current line and highlights the corresponding gutter number in pink and bold.
    - **Scroll Synchronization**: Listens to the TextArea's vertical scrollbar property and programmatically matches the gutter's scroll pane position, keeping the line numbers aligned.
    - **Ctrl + Mouse Wheel Zoom**: Intercepts scroll events. If the control key is down, it increases or decreases the model's font size property.
    - **Floating Find & Replace Dialog**: An overlay pane aligned to the top-right. Features options to "Find Next" (loops back to top if not found), "Replace" (matches current selection), and "Replace All".
    - **Drag & Drop**: Automatically registers files dragged into the editor. If it is a `.txt` file, it triggers a callback to open it.

#### 📄 [FileDrawer.java](file:///c:/Users/RUCHI%20MORE/Desktop/Notepad/src/main/java/ui/FileDrawer.java)
- **Role**: Sidebar navigation listing notes.
- **Key Details**:
  - Positioned on the left side of the `EditorArea` using a `StackPane`.
  - Stays hidden off-screen (`translateX(-WIDTH)`) and slides into view using a smooth `TranslateTransition`.
  - Displays list items using a `FilteredList` wrapping the model's `allNotes` collection. This allows typing in the search bar to filter notes instantly.
  - Implements a custom `ListCell` to format items as `📄 [FileName]`.
  - Supports double-clicking a note to open it.
  - Contains context menus (right-click) and bottom drawer buttons for **Rename** and **Delete** actions, displaying styling-matched modal dialogs.

#### 📄 [StatusBar.java](file:///c:/Users/RUCHI%20MORE/Desktop/Notepad/src/main/java/ui/StatusBar.java)
- **Role**: Bottom status bar displaying information.
- **Key Details**:
  - Binds UI labels directly to the model's properties:
    - File Name: Updates when `currentFile` changes.
    - Auto-Save status: Shows background write states (`Saving...`, `Saved`, `Idle`, `Failed`).
    - Stats: Updates words, characters, and lines count on text modifications.
    - Cursor Pos: Updates line (`Ln`) and column (`Col`) on caret movements.

---

### 5. Controller Orchestrator (`controller`)

#### 📄 [NotepadController.java](file:///c:/Users/RUCHI%20MORE/Desktop/Notepad/src/main/java/controller/NotepadController.java)
- **Role**: The brain of the application. Orchestrates user action, window state changes, and calls the file IO services.
- **Key Details**:
  - **External Change Monitoring**: Adds a focus listener to the stage. When the application gains OS focus, it compares the current file's disk modification timestamp. If the disk timestamp is newer (e.g., edited in another editor), it prompts the user to reload the file.
  - **Safety Checks**: The `confirmCloseCurrent()` method intercepts requests to create a new file, open a file, or close the application. If the model has unsaved changes, it shows a confirmation dialog with Save, Don't Save, and Cancel choices.
  - **Menu Actions**: Manages New, Open/Save, Save As, and Delete routines.
  - **Themes**: Toggles the styling class `.dark-theme` on the Scene root pane.
  - **Keyboard Accelerators**: Registers application-wide hotkeys like `Ctrl + S`, `Ctrl + N`, `Ctrl + F`, `Ctrl + H`, `Ctrl + G` (Go To Line), `Ctrl + /` (Comment / Uncomment current line), `Ctrl + D` (Duplicate current line), and standard zooms.

---

### 6. Stylesheets (`css`)

#### 📄 [theme.css](file:///c:/Users/RUCHI%20MORE/Desktop/Notepad/src/main/resources/css/theme.css)
- **Role**: Implements the cute pastel aesthetic system.
- **Key Details**:
  - Implements variables for primary backgrounds, title bar backgrounds, outlines, and buttons.
  - **Theme Colors**:
    - **Light (Default)**: Cyan (`#8EDFE6`), Pink (`#F46AB8`), Purple (`#8B5CF6`).
    - **Dark**: Dark Cyan (`#1A3038`), Dark Pink (`#6E2D53`), Dark Purple (`#5B3BB5`), dark editor (`#15191C`).
  - **Micro-animations**: Button class `.cute-btn` has scale transitions (`-fx-scale-x`, `-fx-scale-y`) that expand on hover (`1.05x`) and shrink on click (`0.95x`), creating a tactile feel.
  - **Borders & Shadows**: Applies rounded corners (`-fx-border-radius: 16px`) and drop-shadows to panels and dialogues.
