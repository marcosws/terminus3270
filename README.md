# Terminus 3270

> **Versão em Português:** [Português](./README.pt-BR.MD)

[![GitHub Release](https://img.shields.io/github/v/release/marcosws/terminus3270)](https://github.com/marcosws/terminus3270/releases)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.marcosws/terminus3270)](https://central.sonatype.com/artifact/io.github.marcosws/terminus3270)
[![License](https://img.shields.io/github/license/marcosws/terminus3270)](LICENSE)
![Java](https://img.shields.io/badge/Java-11%2B-ED8B00?logo=openjdk&logoColor=white)
![Last Commit](https://img.shields.io/github/last-commit/marcosws/terminus3270)
[![CI](https://img.shields.io/github/actions/workflow/status/marcosws/terminus3270/ci.yml?branch=master)](https://github.com/marcosws/terminus3270/actions)
[![Coverage](https://raw.githubusercontent.com/marcosws/terminus3270/master/.github/badges/jacoco.svg)](https://github.com/marcosws/terminus3270/actions)
[![Branches](https://raw.githubusercontent.com/marcosws/terminus3270/master/.github/badges/branches.svg)](https://github.com/marcosws/terminus3270/actions)



A Java library for automating and interacting with IBM 3270 terminals via `s3270` (`x3270`), using high-level commands to simplify testing and integration with mainframe and legacy systems.

## Overview

**terminus3270** provides an object-oriented Java API for controlling 3270 terminal sessions, encapsulating common operations such as screen reading, field detection by label, text entry, cursor navigation, special keys, waiting for terminal events, and an optional Swing-based interactive viewer.

The two core classes are:
- **`S3270Session`** — manages the underlying `s3270` process, I/O streams, command timeouts, and logging.
- **`S3270Emulator`** — provides the high-level automation API on top of `S3270Session` and optionally launches the interactive Terminal Viewer.

## Version

- **1.1.1**

## Maven Dependency

```xml
<dependency>
    <groupId>io.github.marcosws</groupId>
    <artifactId>terminus3270</artifactId>
    <version>1.1.1</version>
</dependency>
```

## Key Features

- Retrieve the terminal screen in ASCII format (`asciiScreen()`, `getScreen()`)
- Locate labels and field positions (`getPositionField()`, `getPositionStartField()`)
- Send text by label, label with row/column offsets, exact coordinates, or current cursor position
- Navigate the cursor (`up()`, `down()`, `left()`, `right()`, `tab()`, `home()`, `moveCursor()`)
- Press 3270 keys (`enter()`, `PF1`–`PF24`, `PA1`–`PA3`, `clear()`, `reset()`, `deleteField()`, `eraseEOF()`, `eraseInput()`, `backspace()`)
- Send raw `s3270` commands directly (`sendCommand()`)
- Wait for terminal states (`WaitType`) or screen text (`waitForText()`)
- Extract text from positions or relative to field labels (after, before, above, or below)
- Inspect and record automation interactively in `EmulatorMode.VIEWER_MODE`
- Plug in any logging framework through the agnostic `TerminusLogger` interface

## Usage Example

```java
import io.github.marcosws.terminus3270.S3270Emulator;
import io.github.marcosws.terminus3270.S3270Session;
import io.github.marcosws.terminus3270.exceptions.S3270EmulatorException;
import io.github.marcosws.terminus3270.exceptions.S3270SessionException;

public class Main {

    public static void main(String[] args) {
        try (S3270Session session = new S3270Session()) {
            S3270Emulator emulator = new S3270Emulator(session);

            session.connect("host", "23"); // option: emulator.getSession().connect("host", "23");

            // Send text to a field identified by its label
            emulator.sendTextByLabel("Username:", "admin");

            // Press Enter
            emulator.enter();

            // Wait until text appears on the screen (timeout in ms)
            emulator.waitForText("Welcome", 5000);
            System.out.println("Login successful!");

            session.disconnect(); // Option: emulator.getSession().disconnect();
            session.close();      // Option: emulator.getSession().close();
        } catch (S3270SessionException | S3270EmulatorException e) {
            System.err.println("Error interacting with the 3270 terminal: " + e.getMessage());
        }
    }
}
```

## Extensible Logging (`TerminusLogger`)

`terminus3270` has no mandatory logging framework dependency. By default, `S3270Session` uses `NoOpTerminusLogger` (no output). To integrate SLF4J, Log4j2, `java.util.logging`, or a custom logger, implement `TerminusLogger` and pass it to `S3270Session`:

```java
import io.github.marcosws.terminus3270.S3270Emulator;
import io.github.marcosws.terminus3270.S3270Session;
import io.github.marcosws.terminus3270.logger.TerminusLogger;

TerminusLogger logger = new MyTerminusLogger(); // custom TerminusLogger implementation
S3270Session session = new S3270Session(logger);
S3270Emulator emulator = new S3270Emulator(session);
```

You can also customize the `s3270` executable/arguments and environment variables:

```java
S3270Session session = new S3270Session(
    List.of("/usr/bin/s3270", "-model", "3279-2"),
    Map.of("TERM", "xterm"),
    logger
);
```

## Terminal Viewer (`VIEWER_MODE`)

> **Full guide:** See [Terminal Viewer](./TERMINALVIEWER.MD) for detailed instructions on every window, button, and tab.

Open the interactive Swing viewer by passing `EmulatorMode.VIEWER_MODE` to `S3270Emulator`:

```java
S3270Session session = new S3270Session();
S3270Emulator emulator = new S3270Emulator(session, EmulatorMode.VIEWER_MODE);
session.connect("host", "23");

// ... automation steps

// Pauses script execution until the user clicks "Continue" in the Terminal Viewer.
// Works only in EmulatorMode.VIEWER_MODE (in HEADLESS_MODE it logs a warning and continues).
emulator.pauseScript();
```

![Terminus 3270](./images/terminus3270_main_full.png "Terminus 3270")

The Terminal Viewer includes:
- **Framed Screen Panel with Row/Column Ruler** — displays the terminal screen with 1-based row numbers and a column ruler for locating coordinates quickly.
- **Commands Window** — interactive panel for `Send Text` (Right/Left/Above/Below Field), `Send Text Only`, `Send Text By Position`, `Get Position` (start of text), `Get Position After` (input position after label), `Get Text`, `Get Text By Position`, and clipboard/selection helpers.
- **Terminal Keys Window** — clickable buttons for **Navigation** (`Enter`, `Tab`, `Home`, `Backspace`, `Up`, `Down`, `Left`, `Right`), **Edit** (`Clear`, `Reset`, `Delete Field`, `Erase EOF`, `Erase Input`), **PF Keys** (`PF1`–`PF24`), and **PA Keys** (`PA1`–`PA3`).
- **Console Window (`Log`, `Script` & `Command` Tabs)** — opened in a separate window via the **Console** button (matching the main window size) to record executed actions, generate `emulator.*` Java statements, and execute raw `s3270` commands via `sendCommand(command)`.
- **Continue & Abort Session** — resumes `pauseScript()` or aborts execution (closing the session and viewer and throwing `SessionAbortedException`).

---

## `S3270Emulator` API Reference

### Constructors, Session, and Viewer Control

| Method | Description |
|---|---|
| `S3270Emulator(S3270Session session)` | Creates an emulator in `EmulatorMode.HEADLESS_MODE` using the supplied session. |
| `S3270Emulator(S3270Session session, EmulatorMode emulatorMode)` | Creates an emulator using the specified mode and opens the Terminal Viewer when `VIEWER_MODE` is selected. |
| `getSession()` | Returns the current `S3270Session` instance. |
| `getEmulatorMode()` | Returns the active `EmulatorMode` (`HEADLESS_MODE` or `VIEWER_MODE`). |
| `pauseScript()` | Pauses script execution in `VIEWER_MODE` until the user clicks **Continue** (throws `SessionAbortedException` if aborted). |
| `isAborted()` | Returns `true` if the user requested **Abort Session** from the Terminal Viewer. |
| `getScreenContent()` | Returns the current screen content as a `ScreenContent` object. |
| `onClose()` | Close listener callback invoked when the session closes, shutting down the viewer. |

### Screen Reading and Field Detection

| Method | Description |
|---|---|
| `asciiScreen()` | Sends `Ascii()`, retrying up to 10 times (150 ms interval) until non-blank content is present, and returns the raw `s3270` response. |
| `getScreen()` | Sends `Ascii()` without retrying, strips `data:` prefixes and trailing control lines, and returns a `ScreenContent` object. |
| `getPositionField(String screen, String field)` | Finds a label in a screen string and returns the 1-based input position *after* the label as `Optional<CursorPosition>`. |
| `getPositionField(ScreenContent screen, String field)` | Overload of `getPositionField` accepting a `ScreenContent` object. |
| `getPositionStartField(String screen, String field)` | Finds text in a screen string and returns the 1-based position where the matched text *begins* as `Optional<CursorPosition>`. |
| `getPositionStartField(ScreenContent screen, String field)` | Overload of `getPositionStartField` accepting a `ScreenContent` object. |
| `getText(CursorPosition position, int sizeText)` | Extracts up to `sizeText` characters starting at the supplied 1-based `CursorPosition` (returns `""` if out of bounds or invalid). |
| `getText(int row, int col, int sizeTest)` | Overload of `getText` accepting 1-based `row` and `col` integers. |
| `getTextFromField(String field, int sizeText)` | Finds a field by its label and extracts text starting immediately after the label. |
| `getTextBeforeField(String field, int sizeText)` | Extracts text located immediately before a field identified by its label. |
| `getTextBelowField(String field, int sizeText, int offsetRow)` | Extracts text located `offsetRow` rows below a field identified by its label. |
| `getTextAboveField(String field, int sizeText, int offsetRow)` | Extracts text located `offsetRow` rows above a field identified by its label. |

### Text Entry and Cursor Navigation

| Method | Description |
|---|---|
| `sendTextByLabel(String label, String text)` | Finds a field by its label, moves the cursor to the position after the label, and sends the text. |
| `sendTextByLabel(String label, String text, int offsetRow, int offsetCol)` | Finds a field by its label, applies row/column offsets, moves the cursor, and sends the text. |
| `moveAndSendString(int row, int col, String text)` | Moves the cursor to the specified 1-based position and sends text. |
| `moveCursor(int row, int col)` | Sends `MoveCursor(row,col)` to move the cursor to the specified row and column. |
| `moveCursor(CursorPosition position)` | Sends `MoveCursor(row,col)` using the coordinates in a `CursorPosition` object. |
| `sendString(String text)` | Sends text at the current cursor position via `String("...")`. |
| `up()` | Moves the cursor one row up via `Up()`. |
| `down()` | Moves the cursor one row down via `Down()`. |
| `left()` | Moves the cursor one column left via `Left()`. |
| `right()` | Moves the cursor one column right via `Right()`. |
| `tab()` | Moves the cursor to the next editable field via `Tab()`. |
| `home()` | Moves the cursor to the home position via `Home()`. |

### Keyboard, Field Operations, and Raw Commands

| Method | Description |
|---|---|
| `enter()` | Sends `Enter`. |
| `pressPF(PFKey pfKey)` | Presses the PF key represented by `PFKey` (`PF1`–`PF24`) via `PF(n)`. |
| `pressPA(PAKey paKey)` | Presses the PA key represented by `PAKey` (`PA1`–`PA3`) via `PA(n)`. |
| `deleteField()` | Deletes the content of the field containing the cursor via `DeleteField`. |
| `eraseEOF()` | Erases characters from the cursor position to the end of the line/field via `EraseEOF`. |
| `eraseInput()` | Erases unprotected input fields via `EraseInput`. |
| `reset()` | Sends `Reset`. |
| `clear()` | Sends `Clear()` to clear the terminal screen. |
| `backspace()` | Sends `Backspace()`. |
| `sendCommand(String command)` | Sends a raw `s3270` command directly through the session and updates the viewer. |

### Waiting and Timing

| Method | Description |
|---|---|
| `waitFor(WaitType waitType)` | Waits for the specified `WaitType` event (`UNLOCK`, `INPUT_FIELD`, `OUTPUT`, `T3270_MODE`, `NVT_MODE`, `DISCONNECT`) with a default 30-second timeout. |
| `waitFor(WaitType waitType, int seconds)` | Waits for the specified `WaitType` event for up to `seconds` seconds. |
| `waitFor(WaitType waitType, long seconds)` | Overload accepting a `long` timeout in seconds. |
| `waitSeconds(int seconds)` | Waits for the specified number of seconds via `Wait(seconds,Seconds)`. |
| `waitSeconds(long seconds)` | Overload accepting a `long` duration in seconds. |
| `waitForText(String text, int timeoutMillis)` | Repeatedly polls the screen until `text` appears or `timeoutMillis` expires (throws `S3270EmulatorException` on timeout). |
| `sleep(int millis)` | Pauses the current thread for `millis` milliseconds and restores the interrupted flag if interrupted. |

---

## `S3270Session` API Reference

| Method | Description |
|---|---|
| `S3270Session()` | Creates a session using the default `s3270` command and `NoOpTerminusLogger`. |
| `S3270Session(TerminusLogger logger)` | Creates a session using the default `s3270` command and a custom `TerminusLogger`. |
| `S3270Session(List<String> command, Map<String, String> environment)` | Creates a session with a custom `s3270` command/arguments and environment variables. |
| `S3270Session(List<String> command, Map<String, String> environment, TerminusLogger logger)` | Creates a session with custom command/arguments, environment variables, and logger. |
| `connect(String host, String port)` | Starts the `s3270` process and connects to `host:port`. |
| `disconnect()` | Sends `Disconnect` to close the host connection while keeping the session configurable. |
| `quit()` | Sends `Quit` to `s3270` and closes the session resources. |
| `close()` | Closes I/O streams, terminates the `s3270` process, notifies close listeners, and shuts down the executor (`AutoCloseable`). |
| `isConnected()` | Queries `ConnectionState` and returns `true` when `connected-3270` is reported. |
| `checkSession()` | Verifies that the process and I/O streams are initialized; throws `S3270SessionException` otherwise. |
| `sendCommand(String command)` | Sends a command synchronously and waits for `ok` or `error`. |
| `sendCommand(String command, int timeoutMillis)` | Sends a command with a timeout in milliseconds; closes the session and throws `S3270SessionException` on timeout. |
| `getLogger()` | Returns the configured `TerminusLogger`. |
| `addCloseListener(IControlListener listener)` | Registers a listener notified when `close()` finishes. |

## Exception Handling

- **`S3270SessionException`** — thrown on `s3270` process startup errors, uninitialized sessions, command errors, or timeouts.
- **`S3270EmulatorException`** — thrown on high-level automation failures, such as missing field labels or `waitForText` timeouts.
- **`SessionAbortedException`** (extends `S3270EmulatorException`) — thrown when the user clicks **Abort Session** in the Terminal Viewer while paused or running.

```java
try {
    emulator.waitForText("Login successful", 3000);
} catch (SessionAbortedException e) {
    // User aborted the session from the Terminal Viewer
} catch (S3270EmulatorException e) {
    // Field not found or waitForText timed out
}
```

## External Dependency: s3270

`terminus3270` uses [s3270](https://github.com/pmattes/x3270), a scripting-oriented IBM 3270 terminal emulator from the x3270 project.

The `s3270` executable is **not bundled or distributed** with `terminus3270`. Users are responsible for obtaining, installing, and configuring a compatible version for their operating system.

- **Project:** https://github.com/pmattes/x3270
- **Documentation:** https://x3270.miraheze.org/wiki/Main_Page
- **License information:** https://github.com/pmattes/x3270/blob/main/LICENSE.md

`terminus3270` is an independent, open-source project. It is not affiliated with, endorsed by, or sponsored by the x3270 project or its developers.

All rights to `s3270` and the x3270 project remain with their respective copyright holders. Please consult the upstream project for its license terms and installation instructions.

## Tests

The test suite uses **JUnit 5** and **Mockito**, plus a fake `s3270` helper (`ConfigFakeS3270`) for offline integration tests.

Run the test suite with Maven:

```bash
mvn test
```

## Project Structure

- `src/main/java/io/github/marcosws/terminus3270/` — Core classes (`S3270Emulator`, `S3270Session`)
  - `components/` — Data models (`CursorPosition`, `ScreenContent`)
  - `enums/` — Enums (`EmulatorMode`, `PFKey`, `PAKey`, `WaitType`)
  - `exceptions/` — Exceptions (`S3270EmulatorException`, `S3270SessionException`, `SessionAbortedException`)
  - `interfaces/` — Listener and screen interfaces (`IControlListener`, `IScreenContent`)
  - `logger/` — Agnostic logging contracts (`TerminusLogger`, `NoOpTerminusLogger`)
  - `utils/` — Screen framing and column ruler utilities (`Utils`)
  - `viewer/` — Swing Terminal Viewer (`TerminalViewer`, `ManagerViewerContent`, and `viewer/ui/*`)
- `src/test/java/io/github/marcosws/terminus3270/` — Unit and integration tests

## Requirements

- Java 11+
- (Optional) `s3270` installed for real mainframe/host integration

## Author

Marcos Willian de Souza

## Example Projects

See these projects for examples of how to use `terminus3270`:

- [terminus3270-automation-simple](https://github.com/marcosws/terminus3270-automation-simple)
- [terminus3270-logging-examples](https://github.com/marcosws/terminus3270-logging-examples)
