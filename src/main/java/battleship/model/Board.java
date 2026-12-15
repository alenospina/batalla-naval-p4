package battleship.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Tablero 10x10 y flota asociada. El objeto completo se serializa al guardar. */
public final class Board implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final int SIZE = 10;
    private final CellState[][] cells = new CellState[SIZE][SIZE];
    private final List<Ship> ships = new ArrayList<>();
    public Board() {
        for (int r=0;r<SIZE;r++) for (int c=0;c<SIZE;c++) cells[r][c]=CellState.EMPTY;
    }
    public CellState getCell(int row, int col) { return cells[row][col]; }
    public List<Ship> getShips() { return List.copyOf(ships); }
    /** Valida límites y solapamientos antes de añadir un barco. */
    public void placeShip(Ship ship) throws PlacementException {
        for (int[] p : ship.getCells()) {
            if (p[0] < 0 || p[0] >= SIZE || p[1] < 0 || p[1] >= SIZE)
                throw new PlacementException("El barco queda fuera del tablero.");
            if (cells[p[0]][p[1]] != CellState.EMPTY)
                throw new PlacementException("Los barcos no se pueden superponer.");
        }
        ships.add(ship);
        for (int[] p : ship.getCells()) cells[p[0]][p[1]]=CellState.SHIP;
    }
    /** Registra un disparo y marca el barco completo al hundirlo. */
    public ShotResult shoot(int row, int col) {
        CellState state=cells[row][col];
        if (state==CellState.MISS || state==CellState.HIT || state==CellState.SUNK) return ShotResult.ALREADY_SHOT;
        if (state==CellState.EMPTY) { cells[row][col]=CellState.MISS; return ShotResult.WATER; }
        Ship ship=ships.stream().filter(s->s.occupies(row,col)).findFirst().orElseThrow();
        ship.registerHit();
        if (ship.isSunk()) {
            for(int[] p:ship.getCells()) cells[p[0]][p[1]]=CellState.SUNK;
            return ShotResult.SUNK;
        }
        cells[row][col]=CellState.HIT;
        return ShotResult.HIT;
    }
    public int sunkCount() { return (int)ships.stream().filter(Ship::isSunk).count(); }
    public boolean allSunk() { return !ships.isEmpty() && sunkCount()==ships.size(); }
}