package battleship.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Barco serializable compuesto por posiciones del tablero. */
public final class Ship implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String name;
    private final List<int[]> cells;
    private int hits;
    public Ship(String name, List<int[]> cells) {
        this.name = name;
        this.cells = new ArrayList<>();
        for (int[] p : cells) this.cells.add(new int[]{p[0], p[1]});
    }
    public String getName() { return name; }
    public List<int[]> getCells() {
        List<int[]> copy = new ArrayList<>();
        for (int[] p : cells) copy.add(new int[]{p[0], p[1]});
        return copy;
    }
    public boolean occupies(int row, int col) {
        return cells.stream().anyMatch(p -> p[0] == row && p[1] == col);
    }
    public void registerHit() { if (!isSunk()) hits++; }
    public boolean isSunk() { return hits >= cells.size(); }
    public int size() { return cells.size(); }
}