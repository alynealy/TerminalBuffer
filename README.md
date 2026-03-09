# Headless Terminal Engine

A high-performance, headless terminal buffer engine designed to separate core data manipulation from the rendering interface. Built for memory stability, state integrity, and precise coordinate management.

---

## Table of Contents

- [Architecture Overview](#-architecture-overview)
- [Data Model Hierarchy](#-data-model-hierarchy)
- [Memory Management](#-memory-management)
- [Logic & Edge Case Handling](#-logic--edge-case-handling)
- [Technical Trade-offs](#-technical-trade-offs)
- [Roadmap](#-roadmap)

---

## Architecture Overview

The engine is built around a clean separation of concerns: the core buffer logic operates independently of any rendering layer, making it suitable for headless testing, remote rendering, and web-based terminal emulators.

```
┌─────────────────────────────────────────┐
│              TerminalBuffer             │  ← Primary Orchestrator
│  ┌─────────────────┐  ┌──────────────┐  │
│  │  Active Screen  │  │  Scrollback  │  │
│  │  ArrayList<Line>│  │ ArrayDeque   │  │
│  └────────┬────────┘  └──────┬───────┘  │
│           │                  │          │
│      ┌────▼────┐        O(1) push/pop   │
│      │  Line   │                        │
│      └────┬────┘                        │
│           │                             │
│      ┌────▼────┐                        │
│      │  Cell   │  ← char + Attributes   │
│      └─────────┘                        │
└─────────────────────────────────────────┘
```

---

## Data Model Hierarchy

The engine avoids primitive 2D arrays in favor of a compositional, object-oriented hierarchy:

### Cell: Atomic Unit
Each `Cell` is a stateful container holding a character and an **immutable `Attributes` object**, preserving per-character styling (colors, bold, underline, etc.).

### Line: Row Abstraction
Characters are grouped into `Line` objects, enabling optimized row-level operations: clearing, filling, or shifting content for insert mode, without recalculating the entire screen grid.

### TerminalBuffer: Orchestrator
The top-level `TerminalBuffer` manages cursor state and the lifecycle of data as it moves from the active display into historical scrollback storage.

---

## Memory Management

A **Dual-Container System** maintains persistent history without sacrificing active-edit performance:

| Container | Type | Access Pattern | Use Case |
|---|---|---|---|
| Active Screen | `ArrayList<Line>` | O(1) random access | Cursor jumps, direct edits |
| Scrollback History | `ArrayDeque<Line>` | O(1) head/tail ops | Push/pop as screen fills |

As the screen fills, top-most lines are **pushed** into the `ArrayDeque`. The `maxScrollbackSize` limit is enforced in **O(1)** by popping the oldest entries as new ones arrive, no reallocation, no iteration.

---

## Logic & Edge Case Handling

### Cursor Management
All movement commands (absolute or relative) pass through a **validation and clamping layer**. Attempts to move the cursor outside the defined `width × height` boundary are safely anchored to the nearest valid coordinate: no exceptions, no silent corruption.

### Wrapping & Scrolling Pipeline
Line wrapping is integrated directly into the `write()` and `insert()` pipelines:

```
cursorCol >= bufferWidth?
    └─► Reset column, increment row
            └─► cursorRow == bottomRow?
                    └─► Scroll Event:
                            1. Move top Line → Scrollback Deque
                            2. Shift all remaining Lines up
                            3. Initialize new empty Line at bottom
```

---

## Technical Trade-offs

### Object Granularity vs. RAM
Storing an `Attributes` object per `Cell` increases memory overhead compared to bitmasking. This tradeoff was made deliberately to support **modern terminal features** like 24-bit (true) color and complex composite text styles, without requiring future refactoring of the core data model.

### Dual-String Output Pipeline
Two separate serialization methods prevent styling metadata from corrupting test logic:

- **`toRawString()`**: Outputs plain character data for unit test assertions.
- **`toString()`**: Outputs characters wrapped in ANSI escape sequences for UI rendering.

---

## Roadmap

### Dynamic Reflow
The current buffer structure is prepared for a reflow algorithm that recalculates line breaks when the terminal `width` changes at runtime, essential for resizable terminal windows.

### Damage Tracking
For remote or web-based rendering, a **"dirty" flag system** can be layered onto the `Cell` or `Line` level. Only modified cells are transmitted to the renderer rather than the entire buffer, critical for performance over network connections.

### Virtual Terminal Sequence Parser
The modular architecture allows a **VT100/xterm parser** to be attached as an input layer, enabling the engine to interpret raw byte streams (escape sequences, control codes) automatically without changes to the core buffer logic.

---

## Complexity Reference

| Operation | Complexity | Notes |
|---|---|---|
| Cursor move (absolute) | O(1) | ArrayList random access |
| Write character | O(1) amortized | Triggers scroll if at bottom |
| Scroll one line | O(n) | n = visible rows (shift up) |
| Scrollback push/pop | O(1) | ArrayDeque head/tail |
| Scrollback eviction | O(1) | Size-bounded deque |

---
