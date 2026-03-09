package org.example;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        int width = 30;
        int height = 8;
        TerminalBuffer buffer = new TerminalBuffer(width, height, 20);
        int scrollOffset = 0;
        printHelp();
        while (true) {
            renderUI(buffer, scrollOffset, width, height);
            System.out.print("Comandă: ");
            if (!scanner.hasNextLine()) break;
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) continue;
            String[] parts = input.split(" ");
            String cmd = parts[0].toLowerCase();
            try {
                switch (cmd) {
                    case "w": // Write text
                        if (parts.length > 1) {
                            buffer.write(input.substring(2));
                            scrollOffset = 0;
                        }
                        break;
                    case "i":
                        if (parts.length > 1) {
                            buffer.insert(input.substring(2));
                            scrollOffset = 0;
                        }
                        break;
                    case "m":
                        buffer.setCursor(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                        break;
                    case "mu":
                        buffer.moveCursorUp(parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
                        break;
                    case "md":
                        buffer.moveCursorDown(parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
                        break;
                    case "ml":
                        buffer.moveCursorLeft(parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
                        break;
                    case "mr":
                        buffer.moveCursorRight(parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
                        break;
                    case "f":
                        buffer.fillLine(Integer.parseInt(parts[1]), parts[2].charAt(0));
                        break;
                    case "color":
                        buffer.setCurrentAttributes(
                                Integer.parseInt(parts[1]),
                                Integer.parseInt(parts[2]),
                                parts.length > 3 && parts[3].equals("1"),
                                parts.length > 4 && parts[4].equals("1"),
                                parts.length > 5 && parts[5].equals("1")
                        );
                        break;
                    case "up":
                        scrollOffset++;
                        break;
                    case "down":
                        if (scrollOffset > 0) scrollOffset--;
                        break;
                    case "line":
                        buffer.insertEmptyLineAtBottom();
                        scrollOffset = 0;
                        break;
                    case "cls":
                        buffer.clearScreen();
                        scrollOffset = 0;
                        break;
                    case "clear":
                        buffer.clearAll();
                        scrollOffset = 0;
                        break;
                    case "help":
                        printHelp();
                        break;
                    case "exit":
                        return;
                    default:
                        System.out.println("Comandă necunoscută!");
                }
            } catch (Exception e) {
                System.out.println("Eroare: " + e.getMessage());
            }
        }
    }
    private static void renderUI(TerminalBuffer buffer, int offset, int w, int h) {
        System.out.println("\n+" + "-".repeat(w) + "+");
        if (offset == 0) {
            System.out.println(buffer.getScreenAsString(true));
        } else {
            String[] allLines = buffer.getFullContentAsString(true).split("\n");
            int end = allLines.length - 1 - offset;
            int start = end - h + 1;
            for (int i = start; i <= end; i++) {
                if (i >= 0 && i < allLines.length) System.out.println(allLines[i]);
                else System.out.println(" ".repeat(w));
            }
        }
        System.out.println("+" + "-".repeat(w) + "+");
        System.out.println("Cursor: [" + buffer.getCursorRow() + "," + buffer.getCursorCol() + "] | ScrollOffset: " + offset);
    }
    private static void printHelp() {
        System.out.println("\nComenzi disponibile:");
        System.out.println("  w <text>         - Scrie text (overwrite)");
        System.out.println("  i <text>         - Insereaza text (shift)");
        System.out.println("  m <r> <c>        - Cursor absolut");
        System.out.println("  mu/md/ml/mr <n>  - Muta cursor (Up/Down/Left/Right)");
        System.out.println("  f <r> <char>     - Umple randul r cu caracterul char");
        System.out.println("  color <fg> <bg> <bold?> <italic?> <under?> (foloseste 1 pentru true)");
        System.out.println("  line             - Insereaza rând gol la final");
        System.out.println("  up/down          - Scroll vizual in istoric");
        System.out.println("  cls / clear      - Sterge ecran / Sterge tot");
        System.out.println("  help / exit");
    }
}