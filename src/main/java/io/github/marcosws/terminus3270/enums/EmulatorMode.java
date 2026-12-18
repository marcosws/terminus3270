package io.github.marcosws.terminus3270.enums;

/**
 * Execution mode for {@link io.github.marcosws.terminus3270.S3270Emulator}.
 */
public enum EmulatorMode {
	
	/** Runs automation without opening the Swing Terminal Viewer UI. */
	HEADLESS_MODE,
	/** Opens the interactive Swing Terminal Viewer UI alongside script execution. */
	VIEWER_MODE;
	
}
