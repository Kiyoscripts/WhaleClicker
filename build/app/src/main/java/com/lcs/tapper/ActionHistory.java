package com.lcs.tapper;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * [V3] Bounded Undo / Redo snapshot stack for action-list edits ({@code ProfileCodec} blobs).
 * Pure JVM — zero Android imports so it is fully unit-testable off-device.
 */
public final class ActionHistory {

    private static final int DEFAULT_CAP = 32;

    private final int cap;
    private final Deque<String> undoStack = new ArrayDeque<>();
    private final Deque<String> redoStack = new ArrayDeque<>();

    public ActionHistory() {
        this(DEFAULT_CAP);
    }

    public ActionHistory(int cap) {
        this.cap = Math.max(2, cap);
    }

    /** Push the previous action-blob snapshot before applying a mutation. */
    public synchronized void record(String snapshot) {
        String s = snapshot == null ? "" : snapshot;
        if (!undoStack.isEmpty() && s.equals(undoStack.peek())) {
            return;
        }
        undoStack.push(s);
        while (undoStack.size() > cap) {
            undoStack.removeLast();
        }
        redoStack.clear();
    }

    public synchronized boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public synchronized boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /** Pop the last snapshot and push {@code current} onto the redo stack. */
    public synchronized String undo(String current) {
        if (undoStack.isEmpty()) {
            return null;
        }
        redoStack.push(current == null ? "" : current);
        return undoStack.pop();
    }

    /** Pop the next redo snapshot and push {@code current} onto the undo stack. */
    public synchronized String redo(String current) {
        if (redoStack.isEmpty()) {
            return null;
        }
        undoStack.push(current == null ? "" : current);
        return redoStack.pop();
    }

    public synchronized void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}
