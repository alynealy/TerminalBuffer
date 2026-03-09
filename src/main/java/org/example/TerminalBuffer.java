package org.example;
import java.util.*;

/**
 * TerminalBuffer - Core data structure for terminal emulation
 *
 * Design decisions:
 * 1. Screen and scrollback are separate collections for clarity
 * 2. Cells are immutable after creation to prevent accidental modifications
 * 3. Cursor operations always validate bounds
 * 4. Line wrapping happens automatically during write/insert
 * 5. Scrollback is unmodifiable (no direct write access)
 */
public class TerminalBuffer {
    private final int width;
    private final int height;
    private final int maxScrollbackSize;
    private final List<Line> screen;
    private final Deque<Line> scrollback;
    private int cursorRow;
    private int cursorCol;
    private Attributes currentAttributes;

    /**
     * Creates a new terminal buffer
     * @param width number of columns
     * @param height number of rows (screen size)
     * @param maxScrollbackSize maximum lines to keep in scrollback history
     */
    public TerminalBuffer(int width, int height, int maxScrollbackSize) {
        validateDimensions(width, height, maxScrollbackSize);
        this.width = width;
        this.height = height;
        this.maxScrollbackSize = maxScrollbackSize;
        this.screen = new ArrayList<>(height);
        this.scrollback = new ArrayDeque<>();
        this.cursorRow = 0;
        this.cursorCol = 0;
        this.currentAttributes = new Attributes.Builder().build();
        initializeScreen();
    }

    private void validateDimensions(int width, int height, int maxScrollback) {
        if (width <= 0) throw new IllegalArgumentException("Width must be positive");
        if (height <= 0) throw new IllegalArgumentException("Height must be positive");
        if (maxScrollback < 0) throw new IllegalArgumentException("Max scrollback cannot be negative");
    }

    private void initializeScreen() {
        for (int i = 0; i < height; i++) {
            screen.add(new Line(width));
        }
    }

     //Sets current attributes for subsequent write/insert operations
    public void setCurrentAttributes(Attributes attributes) {
        this.currentAttributes = Objects.requireNonNull(attributes, "Attributes cannot be null");
    }

  // Sets current attributes using individual values
    public void setCurrentAttributes(int foreground, int background,
                                     boolean bold, boolean italic, boolean underline) {
        this.currentAttributes = new Attributes.Builder()
                .foreground(foreground)
                .background(background)
                .bold(bold)
                .italic(italic)
                .underline(underline)
                .build();
    }

    public Attributes getCurrentAttributes() {
        return currentAttributes;
    }

    public int getCursorRow() {
        return cursorRow;
    }

    public int getCursorCol() {
        return cursorCol;
    }

   //Sets cursor position, clamped to screen bounds
    public void setCursor(int row, int col) {
        this.cursorRow = clamp(row, 0, height - 1);
        this.cursorCol = clamp(col, 0, width - 1);
    }

    public void moveCursorUp(int steps) {
        if (steps > 0) {
            setCursor(cursorRow - steps, cursorCol);
        }
    }

    public void moveCursorDown(int steps) {
        if (steps > 0) {
            setCursor(cursorRow + steps, cursorCol);
        }
    }


    public void moveCursorLeft(int steps) {
        if (steps > 0) {
            setCursor(cursorRow, cursorCol - steps);
        }
    }

    public void moveCursorRight(int steps) {
        if (steps > 0) {
            setCursor(cursorRow, cursorCol + steps);
        }
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    //Writes text at current cursor position, overriding existing content
    public void write(String text) {
        if (text == null || text.isEmpty()) return;

        for (char c : text.toCharArray()) {
            if (cursorCol >= width) {
                // Line wrapping - move to next line
                cursorCol = 0;
                if (cursorRow < height - 1) {
                    cursorRow++;
                } else {
                    scrollUp();
                }
            }

            screen.get(cursorRow).setCell(cursorCol, c, currentAttributes);
            cursorCol++;
        }
    }

  // Inserts text at current cursor position, shifting existing content right
    public void insert(String text) {
        if (text == null || text.isEmpty()) return;

        for (char c : text.toCharArray()) {
            Line currentLine = screen.get(cursorRow);

            // Shiftăm celulele la dreapta manual pentru a face loc
            for (int i = width - 1; i > cursorCol; i--) {
                Cell target = currentLine.getCell(i);
                Cell source = currentLine.getCell(i - 1);
                target.set(source.getCharacter(), source.getAttributes());
            }

            // Inserăm noul caracter
            currentLine.setCell(cursorCol, c, currentAttributes);

            // Avansăm cursorul cu wrapping
            cursorCol++;
            if (cursorCol >= width) {
                cursorCol = 0;
                if (cursorRow < height - 1) cursorRow++;
                else scrollUp();
            }
        }
    }

  // Fills an entire line with a character using current attributes
    public void fillLine(int row, char c) {
        if (row < 0 || row >= height) {
            throw new IllegalArgumentException("Row out of bounds: " + row);
        }
        screen.get(row).fill(c, currentAttributes);
    }

    // Inserts an empty line at the bottom, pushing top line to scrollback if needed
    public void insertEmptyLineAtBottom() {
        scrollUp();
        cursorRow = height - 1;
        cursorCol = 0;
    }

  //Clears entire screen, cursor returns to home (0,0)
    public void clearScreen() {
        for (Line line : screen) {
            line.clear();
        }
        cursorRow = 0;
        cursorCol = 0;
    }

     //Clears both screen and scrollback history
    public void clearAll() {
        scrollback.clear();
        clearScreen();
    }

    //Scrolls screen up by one line
    private void scrollUp() {
        Line scrolledLine = screen.remove(0);
        scrollback.addLast(scrolledLine);

        while (scrollback.size() > maxScrollbackSize) {
            scrollback.removeFirst();
        }

        screen.add(new Line(width));
    }

     //Gets character at position (supports negative rows for scrollback)
    public char getCharAt(int row, int col) {
        Cell cell = getCellAt(row, col);
        return cell != null ? cell.getCharacter() : 0;
    }

    // Gets attributes at position (supports negative rows for scrollback)
    public Attributes getAttributesAt(int row, int col) {
        Cell cell = getCellAt(row, col);
        return cell != null ? cell.getAttributes() : null;
    }

    // Gets line as string (supports negative rows for scrollback)
    public String getLineAsString(int index) {
        if (index < 0) {
            int scrollIndex = scrollback.size() + index;
            if (scrollIndex >= 0 && scrollIndex < scrollback.size()) {
                List<Line> list = new ArrayList<>(scrollback);
                return list.get(scrollIndex).toRawString();
            }
            return null;
        }
        if (index < screen.size()) {
            return screen.get(index).toRawString();
        }
        return null;
    }

    public String getScreenAsString() {
        return getScreenAsString(false);
    }

    public String getScreenAsString(boolean formatted) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < screen.size(); i++) {
            Line line = screen.get(i);
            sb.append(formatted ? line.toString() : line.toRawString());
            if (i < screen.size() - 1) sb.append("\n");
        }
        return sb.toString();
    }

    public String getFullContentAsString() {
        return getFullContentAsString(false); // Default for testing
    }

    public String getFullContentAsString(boolean formatted) {
        StringBuilder sb = new StringBuilder();
        for (Line line : scrollback) {
            sb.append(formatted ? line.toString() : line.toRawString()).append("\n");
        }
        sb.append(getScreenAsString(formatted));
        return sb.toString();
    }

    private Line getLine(int index) {
        if (index < 0) {
            int scrollbackIndex = scrollback.size() + index;
            if (scrollbackIndex >= 0 && scrollbackIndex < scrollback.size()) {
                Iterator<Line> it = scrollback.iterator();
                for (int i = 0; i < scrollbackIndex; i++) it.next();
                return it.next();
            }
            return null;
        } else if (index < screen.size()) {
            return screen.get(index);
        }
        return null;
    }

    //Gets cell at position (negative row = scrollback)
    private Cell getCellAt(int row, int col) {
        if (col < 0 || col >= width) return null;

        Line line = getLine(row);
        return line != null ? line.getCell(col) : null;
    }

     //Represents text attributes (colors and styles)
    public static class Attributes {
        private final int foreground;
        private final int background;
        private final boolean bold;
        private final boolean italic;
        private final boolean underline;

        private Attributes(Builder builder) {
            this.foreground = builder.foreground;
            this.background = builder.background;
            this.bold = builder.bold;
            this.italic = builder.italic;
            this.underline = builder.underline;
        }
        public String toAnsi() {
            StringBuilder sb = new StringBuilder("\u001B[");
            sb.append("3").append(foreground % 8); // Culoare text
            sb.append(";4").append(background % 8); // Culoare fundal

            if (bold) sb.append(";1");
            if (italic) sb.append(";3");
            if (underline) sb.append(";4");

            sb.append("m");
            return sb.toString();
        }

        public static String getResetCode() {
            return "\u001B[0m";
        }
        public int getForeground() { return foreground; }
        public int getBackground() { return background; }
        public boolean isBold() { return bold; }
        public boolean isItalic() { return italic; }
        public boolean isUnderline() { return underline; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Attributes that = (Attributes) o;
            return foreground == that.foreground &&
                    background == that.background &&
                    bold == that.bold &&
                    italic == that.italic &&
                    underline == that.underline;
        }

        @Override
        public int hashCode() {
            return Objects.hash(foreground, background, bold, italic, underline);
        }

        public static class Builder {
            private int foreground = 7;
            private int background = 0;
            private boolean bold = false;
            private boolean italic = false;
            private boolean underline = false;

            public Builder foreground(int foreground) {
                this.foreground = foreground;
                return this;
            }

            public Builder background(int background) {
                this.background = background;
                return this;
            }

            public Builder bold(boolean bold) {
                this.bold = bold;
                return this;
            }

            public Builder italic(boolean italic) {
                this.italic = italic;
                return this;
            }

            public Builder underline(boolean underline) {
                this.underline = underline;
                return this;
            }

            public Attributes build() {
                return new Attributes(this);
            }

        }
    }

     //Represents a single character cell with its attributes
    private static class Cell {
        private char character;
        private Attributes attributes;

        Cell() {
            this.character = ' ';
            this.attributes = new Attributes.Builder().build();
        }

        void set(char c, Attributes attrs) {
            this.character = c;
            this.attributes = attrs;
        }

        char getCharacter() {
            return character;
        }

        Attributes getAttributes() {
            return attributes;
        }

        @Override
        public String toString() {
            return String.valueOf(character);
        }
    }

     // Represents a single line in the terminal
    private static class Line {
        private final Cell[] cells;
        private final int width;

        Line(int width) {
            this.width = width;
            this.cells = new Cell[width];
            for (int i = 0; i < width; i++) {
                cells[i] = new Cell();
            }
        }

        void setCell(int col, char c, Attributes attrs) {
            if (col >= 0 && col < width) {
                cells[col].set(c, attrs);
            }
        }

        Cell getCell(int col) {
            return (col >= 0 && col < width) ? cells[col] : null;
        }

        void fill(char c, Attributes attrs) {
            for (Cell cell : cells) {
                cell.set(c, attrs);
            }
        }

        void clear() {
            Attributes defaultAttrs = new Attributes.Builder().build();
            for (Cell cell : cells) {
                cell.set(' ', defaultAttrs);
            }
        }

        public String toRawString() {
            StringBuilder sb = new StringBuilder();
            for (Cell cell : cells) {
                sb.append(cell.getCharacter());
            }
            return sb.toString();
        }
        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            for (Cell cell : cells) {
                sb.append(cell.getAttributes().toAnsi());
                sb.append(cell.getCharacter());
                sb.append(Attributes.getResetCode());
            }
            return sb.toString();
        }
    }
}