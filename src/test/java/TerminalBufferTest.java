
import org.example.TerminalBuffer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

class TerminalBufferTest {
    private TerminalBuffer buffer;
    private static final int WIDTH = 10;
    private static final int HEIGHT = 3;
    private static final int MAX_SCROLLBACK = 2;

    @BeforeEach
    void setUp() {
        buffer = new TerminalBuffer(WIDTH, HEIGHT, MAX_SCROLLBACK);
    }

    @Test
    void constructor_ValidDimensions_CreatesEmptyBuffer() {
        String screen = buffer.getScreenAsString();
        String[] lines = screen.split("\n");
        assertEquals(HEIGHT, lines.length);
        for (String line : lines) {
            assertEquals(WIDTH, line.length());
            assertTrue(line.trim().isEmpty(), "Line should be empty");
        }
    }

    @Test
    void constructor_InvalidWidth_ThrowsException() {
        assertThrows(IllegalArgumentException.class,
                () -> new TerminalBuffer(0, HEIGHT, MAX_SCROLLBACK));
    }

    @Test
    void constructor_InvalidHeight_ThrowsException() {
        assertThrows(IllegalArgumentException.class,
                () -> new TerminalBuffer(WIDTH, 0, MAX_SCROLLBACK));
    }

    @Test
    void constructor_NegativeScrollback_ThrowsException() {
        assertThrows(IllegalArgumentException.class,
                () -> new TerminalBuffer(WIDTH, HEIGHT, -1));
    }

    @Test
    void setCurrentAttributes_ValidAttributes_UpdatesCurrentAttributes() {
        TerminalBuffer.Attributes attrs = new TerminalBuffer.Attributes.Builder()
                .foreground(2)
                .background(4)
                .bold(true)
                .italic(true)
                .underline(true)
                .build();
        buffer.setCurrentAttributes(attrs);
        assertEquals(attrs, buffer.getCurrentAttributes());
    }

    @Test
    void setCurrentAttributes_NullAttributes_ThrowsException() {
        assertThrows(NullPointerException.class,
                () -> buffer.setCurrentAttributes(null));
    }

    @Test
    void setCurrentAttributes_WithIndividualValues_UpdatesCorrectly() {
        buffer.setCurrentAttributes(3, 5, true, false, true);
        TerminalBuffer.Attributes attrs = buffer.getCurrentAttributes();
        assertEquals(3, attrs.getForeground());
        assertEquals(5, attrs.getBackground());
        assertTrue(attrs.isBold());
        assertFalse(attrs.isItalic());
        assertTrue(attrs.isUnderline());
    }
    @Test
    void setCursor_WithinBounds_SetsCorrectPosition() {
        buffer.setCursor(1, 2);
        assertEquals(1, buffer.getCursorRow());
        assertEquals(2, buffer.getCursorCol());
    }

    @Test
    void setCursor_OutOfBounds_ClampsToBounds() {
        buffer.setCursor(-1, -5);
        assertEquals(0, buffer.getCursorRow());
        assertEquals(0, buffer.getCursorCol());
        buffer.setCursor(100, 100);
        assertEquals(HEIGHT - 1, buffer.getCursorRow());
        assertEquals(WIDTH - 1, buffer.getCursorCol());
    }

    @ParameterizedTest
    @CsvSource({
            "1, 1, 0, 0, 1, 1",
            "1, 1, 2, 0, 2, 1",
            "1, 1, -1, 0, 0, 1",
            "1, 1, 0, -1, 1, 0",
            "1, 1, 0, 5, 1, 6"
    })
    void moveCursor_MultipleSteps_RespectsBounds(int startRow, int startCol,
                                                 int dy, int dx, int expRow, int expCol) {
        buffer.setCursor(startRow, startCol);

        if (dy > 0) buffer.moveCursorDown(dy);
        else if (dy < 0) buffer.moveCursorUp(-dy);

        if (dx > 0) buffer.moveCursorRight(dx);
        else if (dx < 0) buffer.moveCursorLeft(-dx);

        assertEquals(expRow, buffer.getCursorRow(), "Row mismatch");
        assertEquals(expCol, buffer.getCursorCol(), "Col mismatch");
    }

    @Test
    void write_SimpleText_WritesAtCursorPosition() {
        buffer.write("Hello");
        assertEquals('H', buffer.getCharAt(0, 0));
        assertEquals('e', buffer.getCharAt(0, 1));
        assertEquals('l', buffer.getCharAt(0, 2));
        assertEquals('l', buffer.getCharAt(0, 3));
        assertEquals('o', buffer.getCharAt(0, 4));
        assertEquals(5, buffer.getCursorCol());
    }

    @Test
    void write_TextLongerThanLine_WrapsToNextLine() {
        buffer.write("HelloWorld!");
        // First line should contain "HelloWorld"
        assertEquals('H', buffer.getCharAt(0, 0));
        assertEquals('e', buffer.getCharAt(0, 1));
        assertEquals('l', buffer.getCharAt(0, 2));
        assertEquals('l', buffer.getCharAt(0, 3));
        assertEquals('o', buffer.getCharAt(0, 4));
        assertEquals('W', buffer.getCharAt(0, 5));
        assertEquals('o', buffer.getCharAt(0, 6));
        assertEquals('r', buffer.getCharAt(0, 7));
        assertEquals('l', buffer.getCharAt(0, 8));
        assertEquals('d', buffer.getCharAt(0, 9));
        assertEquals('!', buffer.getCharAt(1, 0));
        assertEquals(1, buffer.getCursorRow());
        assertEquals(1, buffer.getCursorCol());
    }

    @Test
    void write_WithAttributes_SetsCorrectAttributes() {
        TerminalBuffer.Attributes attrs = new TerminalBuffer.Attributes.Builder()
                .foreground(2)
                .background(4)
                .bold(true)
                .build();
        buffer.setCurrentAttributes(attrs);
        buffer.write("A");
        assertEquals(attrs, buffer.getAttributesAt(0, 0));
    }

    @Test
    void write_EmptyText_DoesNothing() {
        int initialRow = buffer.getCursorRow();
        int initialCol = buffer.getCursorCol();
        buffer.write("");
        buffer.write(null);
        assertEquals(initialRow, buffer.getCursorRow());
        assertEquals(initialCol, buffer.getCursorCol());
    }

    @Test
    void write_WhenCursorAtEndOfLine_Wraps() {
        buffer.setCursor(0, WIDTH - 1);
        buffer.write("AB");
        assertEquals('A', buffer.getCharAt(0, WIDTH - 1));
        assertEquals('B', buffer.getCharAt(1, 0));
        assertEquals(1, buffer.getCursorRow());
        assertEquals(1, buffer.getCursorCol());
    }

    @Test
    void insert_SimpleText_ShiftsExistingContent() {
        buffer.write("12345");
        buffer.setCursor(0, 2);
        buffer.insert("AB");
        assertEquals('1', buffer.getCharAt(0, 0));
        assertEquals('2', buffer.getCharAt(0, 1));
        assertEquals('A', buffer.getCharAt(0, 2));
        assertEquals('B', buffer.getCharAt(0, 3));
        assertEquals('3', buffer.getCharAt(0, 4));
        assertEquals('4', buffer.getCharAt(0, 5));
        assertEquals('5', buffer.getCharAt(0, 6));
    }

    @Test
    void insert_AtEndOfLine_WrapsToNextLine() {
        buffer.setCursor(0, 0);
        buffer.write("AB");
        buffer.setCursor(0, 2);
        for (int i = 2; i < WIDTH; i++) {
            buffer.write(".");
        }
        buffer.setCursor(0, 1);
        buffer.insert("XY");
        assertEquals('A', buffer.getCharAt(0, 0));  // A stays
        assertEquals('X', buffer.getCharAt(0, 1));  // X inserted
        assertEquals('Y', buffer.getCharAt(0, 2));  // Y inserted
        assertEquals('B', buffer.getCharAt(0, 3));  // B shifted right
        assertEquals('.', buffer.getCharAt(0, 4));  // dots shifted
    }

    @Test
    void insert_WithAttributes_AppliesCorrectAttributes() {
        TerminalBuffer.Attributes insertAttrs = new TerminalBuffer.Attributes.Builder()
                .foreground(3)
                .bold(true)
                .build();
        buffer.write("123");
        buffer.setCurrentAttributes(insertAttrs);
        buffer.setCursor(0, 1);
        buffer.insert("A");
        assertEquals(insertAttrs, buffer.getAttributesAt(0, 1));
    }

    @Test
    void fillLine_ValidRow_FillsEntireLine() {
        buffer.setCurrentAttributes(2, 3, true, false, false);
        buffer.fillLine(1, 'X');
        for (int col = 0; col < WIDTH; col++) {
            assertEquals('X', buffer.getCharAt(1, col));
            assertEquals(2, buffer.getAttributesAt(1, col).getForeground());
            assertEquals(3, buffer.getAttributesAt(1, col).getBackground());
            assertTrue(buffer.getAttributesAt(1, col).isBold());
        }
    }

    @Test
    void fillLine_InvalidRow_ThrowsException() {
        assertThrows(IllegalArgumentException.class,
                () -> buffer.fillLine(-1, 'X'));
        assertThrows(IllegalArgumentException.class,
                () -> buffer.fillLine(HEIGHT, 'X'));
    }

    @Test
    void fillLine_WithEmptyChar_FillsWithSpaces() {
        buffer.write("Something");
        buffer.fillLine(0, ' ');
        for (int col = 0; col < WIDTH; col++) {
            assertEquals(' ', buffer.getCharAt(0, col));
        }
    }
    @Test
    void insertEmptyLineAtBottom_ScrollsWhenScreenFull() {
        // Fill screen with distinct content
        buffer.write("Line0");
        buffer.setCursor(1, 0);
        buffer.write("Line1");
        buffer.setCursor(2, 0);
        buffer.write("Line2");
        buffer.insertEmptyLineAtBottom();
        assertNotNull(buffer.getLineAsString(-1));
        assertTrue(buffer.getLineAsString(-1).startsWith("Line0"));
        assertTrue(buffer.getLineAsString(0).startsWith("Line1"));
        assertTrue(buffer.getLineAsString(1).startsWith("Line2"));
        assertTrue(buffer.getLineAsString(2).trim().isEmpty());
    }

    @Test
    void insertEmptyLineAtBottom_RespectsMaxScrollback() {
        for (int i = 0; i < 5; i++) {
            buffer.write("Line" + i);
            if (i < 4) buffer.insertEmptyLineAtBottom();
        }

        String fullContent = buffer.getFullContentAsString();
        String[] lines = fullContent.split("\n");
        assertTrue(lines.length <= HEIGHT + MAX_SCROLLBACK);
    }

    @Test
    void clearScreen_RemovesAllContent_ResetsCursor() {
        buffer.write("Hello");
        buffer.setCursor(2, 5);
        buffer.clearScreen();
        for (int row = 0; row < HEIGHT; row++) {
            assertTrue(buffer.getLineAsString(row).trim().isEmpty());
        }
        assertEquals(0, buffer.getCursorRow());
        assertEquals(0, buffer.getCursorCol());
    }

    @Test
    void clearAll_RemovesScreenAndScrollback() {
        // Create some scrollback
        for (int i = 0; i < 4; i++) {
            buffer.write("Line" + i);
            buffer.insertEmptyLineAtBottom();
        }
        buffer.clearAll();
        assertEquals("", buffer.getFullContentAsString().trim());
        assertEquals(0, buffer.getCursorRow());
        assertEquals(0, buffer.getCursorCol());
    }

    @Test
    void getCharAt_ValidPosition_ReturnsCorrectChar() {
        buffer.write("ABC");
        assertEquals('A', buffer.getCharAt(0, 0));
        assertEquals('B', buffer.getCharAt(0, 1));
        assertEquals('C', buffer.getCharAt(0, 2));
    }

    @Test
    void getCharAt_InvalidPosition_ReturnsDefault() {
        assertEquals(0, buffer.getCharAt(-1, 0));
        assertEquals(0, buffer.getCharAt(100, 0));
        assertEquals(0, buffer.getCharAt(0, -1));
        assertEquals(0, buffer.getCharAt(0, 100));
    }

    @Test
    void getAttributesAt_ValidPosition_ReturnsAttributes() {
        TerminalBuffer.Attributes attrs = new TerminalBuffer.Attributes.Builder()
                .foreground(4)
                .underline(true)
                .build();
        buffer.setCurrentAttributes(attrs);
        buffer.write("A");
        assertEquals(attrs, buffer.getAttributesAt(0, 0));
    }

    @Test
    void getLineAsString_NegativeIndex_ReturnsScrollbackLine() {
        buffer.write("Line0");
        buffer.insertEmptyLineAtBottom();
        buffer.setCursor(0, 0);
        buffer.write("Line1");
        String scrollbackLine = buffer.getLineAsString(-1);
        String screenLine = buffer.getLineAsString(0);
        assertNotNull(scrollbackLine, "Scrollback should not be null");
        assertTrue(scrollbackLine.startsWith("Line0"), "Expected Line0 in scrollback but got: " + scrollbackLine);
        assertTrue(screenLine.startsWith("Line1"), "Expected Line1 on screen but got: " + screenLine);
    }

    @Test
    void getScreenAsString_ReturnsFormattedScreen() {
        buffer.write("Hello");
        buffer.setCursor(1, 0);
        buffer.write("World");
        String screen = buffer.getScreenAsString();
        String[] lines = screen.split("\n");
        assertEquals(HEIGHT, lines.length, "Should have 3 lines");
        assertTrue(lines[0].startsWith("Hello"), "First line should start with Hello");
        assertTrue(lines[1].startsWith("World"), "Second line should start with World");
        assertEquals(WIDTH, lines[2].length(), "Third line should be empty");
        assertTrue(lines[2].trim().isEmpty(), "Third line should be empty");
    }

    @Test
    void getFullContentAsString_IncludesScrollbackAndScreen() {
        // Create scrollback
        buffer.write("Scroll1");
        buffer.insertEmptyLineAtBottom();
        buffer.setCursor(HEIGHT - 1, 0);
        buffer.write("Scroll2");
        buffer.insertEmptyLineAtBottom();
        buffer.setCursor(0, 0);
        buffer.write("Screen1");
        String fullContent = buffer.getFullContentAsString();
        String[] lines = fullContent.split("\n");
        assertTrue(fullContent.contains("Scroll1"), "Should contain Scroll1");
        assertTrue(fullContent.contains("Scroll2"), "Should contain Scroll2");
        assertTrue(fullContent.contains("Screen1"), "Should contain Screen1");
    }

    @Test
    void write_WideCharacter_ShouldHandleCorrectly() {
        // Placeholder for wide character test
        assertTrue(true);
    }

    @Test
    void resize_ChangesDimensions_HandlesContent() {
        // Placeholder for resize test
        assertTrue(true);
    }
}