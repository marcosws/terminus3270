package io.github.marcosws.terminus3270.utils;

public class Utils {
	
	/**
	 * Wraps the given text in a box so it can be displayed in a JTextArea.
	 * Handles multi-line text (e.g. a full 3270 screen) and pads each line
	 * to the width of the longest one.
	 *
	 * @param text the text retrieved from the 3270 terminal
	 * @return the framed text
	 */
	public static String frameText(String text) {
		
		int count = 1;
		final String MARGIN = "  ";
		
	    if (text == null) {
	        text = "";
	    }

	    String[] lines = text.replace("\t", "    ").split("\\R", -1);

	    int width = 0;
	    for (String line : lines) {
	        width = Math.max(width, line.length());
	    }

	    String horizontalBorder = "─".repeat(width + 2);
	    StringBuilder framed = new StringBuilder();

	    framed.append(ruler(width, 3))
	          .append("\n")
	    	  .append(MARGIN)
		      .append('┌')
		      .append(horizontalBorder)
		      .append("┐\n");
	   
	    for (String line : lines) {
	        framed.append(numberDecimalFormat(count ++))
	        	  .append("│ ")
	              .append(line)
	              .append(" ".repeat(width - line.length()))
	              .append(" │\n");
	    }
	    
	    framed.append(MARGIN)
	          .append('└')
	          .append(horizontalBorder)
	          .append('┘');

	    return framed.toString();
	}
	
	private static String numberDecimalFormat(int number) {
		return String.format("%02d", number);
	}
	
  	private static String ruler(int size, int margin) {
  		
		StringBuilder rulerU = new StringBuilder();
		StringBuilder rulerD = new StringBuilder();
		int countU = 0;
		int countD = 0;
		
		for(int i = 0; i < margin; i++) {
			rulerU.append(" ");
			rulerD.append(" ");
		}
		
		for(int i = 0; i < size; i++) {
		    if(i == 0){
			    rulerD.append("0");
			}
		    else if(countU > 9){
			    countD++;
			    rulerD.append(String.valueOf(countD));
			}
			else{
			    rulerD.append(" ");
			}
			if(countU > 9) countU = 0;
			rulerU.append(String.valueOf(countU));
			countU++;
		}
		return new StringBuilder()
    		.append(rulerD.toString())
    		.append("\n")
    		.append(rulerU.toString())
    		.toString();
	}
	

}
