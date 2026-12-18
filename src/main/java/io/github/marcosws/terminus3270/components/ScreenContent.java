package io.github.marcosws.terminus3270.components;

/**
 * Holds the ASCII text content of a 3270 terminal screen.
 */
public class ScreenContent {
	
	private String content;
	
	/**
	 * Creates a {@link ScreenContent} initialized with the given screen text.
	 *
	 * @param content the ASCII screen text
	 */
	public ScreenContent(String content) {
		this.content = content;
	}
	
	/**
	 * Creates an empty {@link ScreenContent} instance.
	 */
	public ScreenContent() {
		
	}

	/**
	 * Returns the stored ASCII screen text.
	 *
	 * @return the screen text, or {@code null} if not set
	 */
	public String getContent() {
		return content;
	}

	/**
	 * Updates the stored ASCII screen text.
	 *
	 * @param content the screen text to store
	 */
	public void setContent(String content) {
		this.content = content;
	}
	

}
