package io.github.marcosws.terminus3270.components;

/**
 * Immutable row and column coordinates on the 3270 screen.
 * Coordinates must be non-negative ({@code >= 0}).
 */
public class CursorPosition {
	
	private final int row;
	private final int col;
	
	/**
	 * Creates a new {@link CursorPosition} with the specified row and column.
	 *
	 * @param row the row coordinate (must be {@code >= 0})
	 * @param col the column coordinate (must be {@code >= 0})
	 * @throws IllegalArgumentException if {@code row < 0} or {@code col < 0}
	 */
	public CursorPosition(int row, int col) {
		if (row < 0 || col < 0) {
			throw new IllegalArgumentException(
					"Cursor position cannot be negative: row=" + row + ", col=" + col
			);
		}
		this.row = row;
		this.col = col;
	}
	
	/**
	 * Returns the row coordinate.
	 *
	 * @return the row index
	 */
	public int getRow() {
		return row;
	}
	
	/**
	 * Returns the column coordinate.
	 *
	 * @return the column index
	 */
	public int getCol() {
		return col;
	}
	
	/**
	 * Returns a new {@link CursorPosition} offset by the given row and column deltas.
	 *
	 * @param dRow the row delta to add
	 * @param dCol the column delta to add
	 * @return a new {@link CursorPosition} at {@code (row + dRow, col + dCol)}
	 * @throws IllegalArgumentException if the resulting coordinates are negative
	 */
	public CursorPosition offset(int dRow, int dCol) {
		return new CursorPosition(this.row + dRow, this.col + dCol);
	}
	
	@Override
	public String toString() {
		return "CursorPosition[row=" + row + ", col=" + col + "]";
	}
	
	@Override
	public boolean equals(Object obj) {
		if (this == obj) 
			return true;
		if (!(obj instanceof CursorPosition)) 
			return false;
		CursorPosition other = (CursorPosition) obj;
		return row == other.row && col == other.col;
	}
	
	@Override
	public int hashCode() {
		return 31 * row + col;
	}

}
