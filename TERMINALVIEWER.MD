# TerminalViewer User Guide

> **Versão em Português:** [TERMINALVIEWER.pt-BR.MD](./TERMINALVIEWER.pt-BR.MD)

**TerminalViewer** is the Swing graphical interface of **terminus3270**, designed to inspect 3270 terminal screens in real time, test interactions manually, run raw `s3270` commands, and generate ready-to-use Java code snippets for your automation scripts.

---

## 1. Enabling TerminalViewer

To launch **TerminalViewer**, instantiate `S3270Emulator` with `EmulatorMode.VIEWER_MODE`. Whenever you want to pause your Java script to inspect or interact with the screen, call `emulator.pauseScript()`:

```java
import io.github.marcosws.terminus3270.S3270Emulator;
import io.github.marcosws.terminus3270.S3270Session;
import io.github.marcosws.terminus3270.enums.EmulatorMode;
import io.github.marcosws.terminus3270.exceptions.SessionAbortedException;

public class ViewerExample {

    public static void main(String[] args) {
        try (S3270Session session = new S3270Session()) {
            S3270Emulator emulator = new S3270Emulator(session, EmulatorMode.VIEWER_MODE);
            session.connect("host", "23");

            emulator.asciiScreen();

            // Pauses the script until the user clicks "Continue" in TerminalViewer
            emulator.pauseScript();

            // Resumes automation after clicking "Continue"
            emulator.enter();
        } catch (SessionAbortedException e) {
            System.out.println("Session aborted by the user in TerminalViewer.");
        }
    }
}
```

> **Note:** In `EmulatorMode.HEADLESS_MODE`, `pauseScript()` simply logs a warning and continues execution without opening the GUI.

---

## 2. Main Window (`Terminus 3270 - Terminal Viewer`)

When started in `VIEWER_MODE`, the main window opens with the top action toolbar, the central 3270 screen area, and the status bar at the bottom.

[image: (Overview of the TerminalViewer main window showing the top toolbar buttons, the 3270 screen with column/row ruler in the center, and the status bar at the bottom)]

### 2.1 Top Action Toolbar

- **`Continue`** *(green)*: disabled during normal script execution and automatically enabled when `emulator.pauseScript()` pauses the script. Clicking it resumes Java execution.
- **`Commands`**: opens the floating **Terminal Commands** window (to the left of the main window) to send/read text and locate field coordinates.
- **`Keys`**: opens the floating **Terminal Keys** window (to the right of the main window) containing navigation, editing, PF, and PA keys.
- **`Console`**: opens the separate **Terminal Console** window (matching the main window size) with the **Log**, **Script**, and **Command** tabs.
- **`Abort Session`** *(red)*: opens a confirmation dialog to terminate the session and close the viewer.

[image: (Close-up of the top toolbar showing the "Continue", "Commands", "Keys", "Console", and "Abort Session" buttons)]

### 2.2 3270 Screen with Ruler and Line Numbers (`ScreenPanel`)

The central area displays the current ASCII terminal screen on a black background using a monospaced font:
- **Top column ruler**: helps you identify the exact column of any label or field.
- **Left row numbers** (`01`, `02`, ...): helps you identify the exact 1-based row number.
- **Mouse text selection**: you can highlight text directly on the screen and copy it into the **Terminal Commands** window fields.

### 2.3 Status Bar and Window Close (`X`)

- The **StatusBar** at the bottom shows status updates (such as `"Viewer ready"`, `"Script paused — click Continue"`, command results, and errors).
- Clicking **`Abort Session`** or the main window close button (**`X`**) prompts for confirmation (`"Encerrar a sessão e fechar o viewer?"`):
  - **Yes**: closes the `s3270` session, disposes all auxiliary windows, and aborts any paused script by throwing `SessionAbortedException`.
  - **No**: keeps the main window and active session open.

[image: (Confirmation dialog "Abort Session" shown when clicking "Abort Session" or closing the main window, with Yes and No options)]

---

## 3. `Terminal Commands` Window (`Commands` Button)

Click **`Commands`** in the top toolbar to open the field and text manipulation panel.

[image: (Clicking the "Commands" button in the main window to open the "Terminal Commands" side window)]

### 3.1 Available Fields

| Field | Purpose |
|---|---|
| **`Field (Label):`** | Reference label text on the screen (e.g., `Username:`). |
| **`Field (Value):`** | Text to send, text to search with `Get Position`, or the value returned by read buttons. |
| **`Direction:`** | Position relative to the label: `Right Field`, `Left Field`, `Above Field`, or `Below Field`. |
| **`Size:`** | Number of characters to read (default: `20`). |
| **`Row:`** and **`Col:`** | 1-based coordinates populated automatically by `Get Position` / `Get Position After Field` or entered manually. |

### 3.2 Copy and Selection Buttons

- **`Copy Text Screen (Clipboard)`**: copies the full screen text to the system clipboard and records an `emulator.getScreen()` snippet in the **Script** tab.
- **`Copy Selected To Field (Label)`**: copies the text currently selected on the main screen into `Field (Label):`.
- **`Copy Selected To Field (Value)`**: copies the text currently selected on the main screen into `Field (Value):`.

[image: (Selecting a label on the 3270 screen and clicking "Copy Selected To Field (Label)" in the "Terminal Commands" window)]

### 3.3 Text Entry Buttons

- **`Send Text`**: sends the value in `Field (Value):` at the current cursor position (`emulator.sendString(...)`).
- **`Send Text By Field (Label)`**: locates the label in `Field (Label):`, moves the cursor according to `Direction:`, and sends `Field (Value):` (`emulator.sendTextByLabel(...)`).
- **`Send Text By Position`**: enabled once `Row:` and `Col:` are filled; moves the cursor to `(Row, Col)` and sends `Field (Value):` (`emulator.moveAndSendString(row, col, text)`).

[image: (Filling in "Field (Label):", "Field (Value):", and "Direction:" before clicking "Send Text By Field (Label)")]

### 3.4 Screen Reading and Position Lookup Buttons

- **`Get Text`**: reads `Size:` characters relative to `Field (Label):` in the selected `Direction:` (`getTextFromField`, `getTextBeforeField`, `getTextAboveField`, or `getTextBelowField`) and displays the result in `Field (Value):`.
- **`Get Position`**: locates the text entered in `Field (Value):`, fills `Row:`, `Col:`, and `Size:` with the starting position of the matched text (`emulator.getPositionStartField(...)`), and records the snippet in the **Script** tab.
- **`Get Position After Field`**: locates the label in `Field (Label):`, fills `Row:` and `Col:` with the input position immediately *after* the label (`emulator.getPositionField(...)`), and enables the position-based buttons.
- **`Get Text From Position`**: enabled once `Row:` and `Col:` are filled; reads `Size:` characters starting at `(Row, Col)` (`emulator.getText(new CursorPosition(row, col), size)`) and writes the value to `Field (Value):`.
- **`Clear Field`s`**: clears `Field (Label):`, `Field (Value):`, `Row:`, and `Col:`, and resets `Size:` to `20`.

[image: (Clicking "Get Position After Field" to populate "Row:" and "Col:" automatically and enable "Send Text By Position" and "Get Text From Position")]

---

## 4. `Terminal Keys` Window (`Keys` Button)

Click **`Keys`** in the top toolbar to open the virtual 3270 keypad.

[image: (Clicking the "Keys" button in the main window to open the "Terminal Keys" side window)]

The buttons are organized into four groups:
- **Navigation**: `Enter`, `Tab`, `Home`, `Backspace`, and the directional grid **`Up`**, **`Down`**, **`Left`**, **`Right`**.
- **Edit**: `Clear`, `Reset`, `Delete Field`, `Erase EOF`, `Erase Input`.
- **PF Keys**: `PF1` through `PF24` (`emulator.pressPF(PFKey.PFn)`).
- **PA Keys**: `PA1`, `PA2`, `PA3` (`emulator.pressPA(PAKey.PAn)`).

Clicking any key:
1. Sends the corresponding command to the `s3270` session immediately.
2. Refreshes the main screen with the host response.
3. Logs the action in the **Log** tab and appends the corresponding Java call to the **Script** tab.

[image: (Clicking a key such as "Enter", "Up", or "PF3" in the "Terminal Keys" window and observing the updated screen)]

---

## 5. `Terminal Console` Window (`Console` Button)

Click **`Console`** in the top toolbar to open a separate window (sized to match the main window) containing the **Log**, **Script**, and **Command** tabs. Closing this window with `X` hides it without discarding history—click **`Console`** again to reopen it.

[image: (Clicking the "Console" button in the main window to open the separate "Terminal Console" window)]

### 5.1 `Log` Tab

Chronologically records every action triggered in the viewer (keys sent, field reads, text entries, raw commands, script resume, and errors).
- Click **`Copy Log to Clipboard`** at the top of the tab to copy the entire log to the system clipboard.

[image: ("Log" tab inside "Terminal Console" showing the "Copy Log to Clipboard" button at the top and timestamped action entries)]

### 5.2 `Script` Tab

Automatically generates Java code corresponding to your interactions in **Commands**, **Keys**, and the **Command** tab (with syntax highlighting for `S3270Emulator` methods and the `PFKey`, `PAKey`, `WaitType`, and `EmulatorMode` enums).
- Click **`Copy Script to Clipboard`** at the top of the tab to copy the generated script directly into your Java project.

[image: ("Script" tab inside "Terminal Console" showing the "Copy Script to Clipboard" button at the top and syntax-highlighted Java code)]

### 5.3 `Command` Tab

Lets you test raw `s3270` protocol commands directly from the UI via `emulator.sendCommand(command)`:
1. Enter a command in the top input field (e.g., `Query(ConnectionState)`, `Ascii()`, `MoveCursor(5,10)`).
2. Click **`Send Command`** (or press **Enter** in the text field).
3. View the full `s3270` response in the output area below; the call `emulator.sendCommand("...");` is also appended to the **Script** tab.

[image: ("Command" tab inside "Terminal Console" with an s3270 command typed in the input field, clicking "Send Command", and the response shown below)]

---

## 6. Recommended Workflow for Building Automation Scripts

1. Run your Java script in `EmulatorMode.VIEWER_MODE` with `emulator.pauseScript()` at the screen you want to automate.
2. Open **`Commands`**, **`Keys`**, and **`Console`** as needed.
3. Interact with the 3270 screen (select labels, test `Get Text` / `Send Text By Field (Label)`, press `PF`/`PA`/arrow keys, or run raw commands in the `Command` tab).
4. In **Terminal Console**, open the **`Script`** tab and click **`Copy Script to Clipboard`**.
5. Paste the generated calls into your Java code and click **`Continue`** on the main window (or **`Abort Session`** to stop execution).
