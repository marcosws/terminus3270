package io.github.marcosws.terminus3270.viewer;

import io.github.marcosws.terminus3270.components.ScreenContent;
import io.github.marcosws.terminus3270.enums.EmulatorMode;
import io.github.marcosws.terminus3270.exceptions.SessionAbortedException;
import io.github.marcosws.terminus3270.interfaces.IScreenContent;
import io.github.marcosws.terminus3270.logger.NoOpTerminusLogger;
import io.github.marcosws.terminus3270.logger.TerminusLogger;
import io.github.marcosws.terminus3270.viewer.ui.UIComponents;

public abstract class ManagerViewerContent extends UIComponents implements IScreenContent {
	
	private final TerminusLogger logger;
	private final Object pauseLock = new Object();
	private TerminalViewer terminalViewer;
	private EmulatorMode emulatorMode;
	private boolean paused;
	private volatile boolean aborted;
	

	
	/**
	 * Returns the {@link EmulatorMode} configured for this emulator instance.
	 *
	 * @return the active {@link EmulatorMode}
	 */
	public EmulatorMode getEmulatorMode() {
		return emulatorMode;
	}

	public ManagerViewerContent(EmulatorMode mode, TerminusLogger logger) {
		this.emulatorMode = mode;
		this.logger = (logger != null) ? logger : NoOpTerminusLogger.INSTANCE;
	}
	
	protected void showViewer() {
		if (emulatorMode == EmulatorMode.VIEWER_MODE) {
			terminalViewer = new TerminalViewer(
			        this::continueScreen,
			        this::handleSendTextFromViewer,
			        this::handleSendOnlyTextFromViewer,
			        this::handleGetCursorFromViewer,
			        this::handleGetPositionAfterFieldFromViewer, 
			        this::handleGetTextFromViewer,
			        this::handleGetTextByCursorFromViewer,
			        this::handleSendTextByPositionFromViewer,
			        this::handleKeyFromViewer,
			        this::handleSendCommandFromViewer,
			        this::handleAbortSessionFromViewer);
			terminalViewer.show();
			setStatus("Viewer ready");
		}
	}
	
	/**
	 * Método chamado pelo botão "Send Text" do TerminalViewer.
	 * Deve ser sobrescrito ou implementado pela classe filha (S3270Emulator).
	 */
	protected void handleSendTextFromViewer(String field, String text, String direction) {
	    // implementação padrão vazia – a classe filha sobrescreve
	}
	
	/** Chamado pelo botão Get Text – deve retornar o valor lido */
	protected String handleGetTextFromViewer(String field, int size, String direction) {
	    return ""; // sobrescrito no S3270Emulator
	}
	
	protected void handleKeyFromViewer(String keyName) {
	    // sobrescrito no S3270Emulator
	}
	
	/** fieldLabel → "row,col" */
	protected String handleGetCursorFromViewer(String fieldLabel) {
	    return "0,0";
	}

	/** (row, col, size) → texto */
	protected String handleGetTextByCursorFromViewer(Integer row, Integer col, Integer size) {
	    return "";
	}

	protected void handleAbortSessionFromViewer() {
	    // sobrescrito no S3270Emulator
	}
	
	/** fieldLabel → "row,col" (posição após o label — getPositionField) */
	protected String handleGetPositionAfterFieldFromViewer(String fieldLabel) {
	    return "0,0";
	}

	/** (row, col, text) — Send Text By Position */
	protected void handleSendTextByPositionFromViewer(Integer row, Integer col, String text) {
	    // sobrescrito no S3270Emulator
	}
	/** text - Send Only Text */
	protected void handleSendOnlyTextFromViewer(String text) {
		
	}

	/** (command) → resposta do s3270 */
	protected String handleSendCommandFromViewer(String command) {
		return "";
	}
	
	protected final void pauseScreenViewer() {
		
		if (emulatorMode != EmulatorMode.VIEWER_MODE) {
			logger.warn("pauseScript() was called without a viewer; continuing execution");
			return;
		}
		
		// Se já foi abortado antes de pausar, não espera Continue
	    if (aborted) {
	    	throw new SessionAbortedException("Session aborted by user");
	    }
		
		synchronized (pauseLock) {
			paused = true;
			terminalViewer.setContinueEnabled(true);
			logger.info("Script paused; wainting for Continue in the Terminal Viewer");
			while(paused) {
				try {
					pauseLock.wait();
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					paused  = false;
					terminalViewer.setContinueEnabled(false);
					throw new IllegalStateException("Interrupted while wanting for Continue",e);
				}
			}
			if (terminalViewer != null) {
	            terminalViewer.setContinueEnabled(false);
	        }
		}
		
		// Saiu do pause porque o usuário abortou → interrompe o script
	    if (aborted) {
	        throw new SessionAbortedException("Session aborted by user");
	    }
		
	}
	
	private void continueScreen() {
		synchronized (pauseLock) {
			if(!paused) {
				return;
			}
			paused = false;
			if (terminalViewer != null) {
				terminalViewer.setContinueEnabled(false);
			}
			pauseLock.notifyAll();
		}
	}
	
	/** Acorda a thread do script (Continue ou Abort). */
	private void releasePause() {
	    synchronized (pauseLock) {
	        paused = false;
	        if (terminalViewer != null) {
	            terminalViewer.setContinueEnabled(false);
	        }
	        pauseLock.notifyAll();
	    }
	}
	
	protected void updateScreenViewer() {
		
		ScreenContent screenContent = this.getScreenContent();
		switch (emulatorMode) {
			case HEADLESS_MODE:
				logger.debug("Current screen:\n{}", screenContent.getContent());
				break;
			case VIEWER_MODE:
				logger.debug("[VIEWER MODE] Current screen:\n{}", screenContent.getContent());
				this.terminalViewer.updateScreen(screenContent.getContent());
				break;
			default:
				throw new IllegalArgumentException("Modo de emulador desconhecido: " + emulatorMode);
		}
		
	}
	
	protected void closeViewer() {
		releasePause();
		if (terminalViewer != null) {
			terminalViewer.close();
			terminalViewer = null;
		}
	}
	
	protected void setStatus(String message) {
	    if (terminalViewer != null) {
	        terminalViewer.getStatusBar().setStatus(message);
	    }
	}
	
	/** Indica se o usuário pediu Abort Session no viewer. */
	public boolean isAborted() {
	    return aborted;
	}

	protected void markAborted() {
	    aborted = true;
	}
	

}
