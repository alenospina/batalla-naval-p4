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
    /** Crea un tablero 10x10 vacío.
     */
    public Board() {
        for (int r=0;r<SIZE;r++) for (int c=0;c<SIZE;c++) cells[r][c]=CellState.EMPTY;
    }
    /** Obtiene el estado de una casilla.
     * @param row fila entre 0 y 9
     * @param col columna entre 0 y 9
     * @return estado actual de la casilla
     */
    public CellState getCell(int row, int col) { return cells[row][col]; }
    /** Devuelve una copia de la lista de barcos.
     * @return lista inmutable de barcos del tablero
     */
    public List<Ship> getShips() { return List.copyOf(ships); }
    /** Indica si un barco cabe sin salirse ni superponerse.
     * @param ship barco candidato
     * @return {@code true} cuando cada casilla está dentro del tablero y libre
     */
    public boolean canPlaceShip(Ship ship) {
        for (int[] p : ship.getCells()) {
            if (p[0] < 0 || p[0] >= SIZE || p[1] < 0 || p[1] >= SIZE
                    || cells[p[0]][p[1]] != CellState.EMPTY) return false;
        }
        return true;
    }
    /** Valida límites y solapamientos antes de añadir un barco. */
    /** Coloca un barco validando sus límites y sus casillas.
     * @param ship barco que se añadirá
     * @throws PlacementException si el barco sale del tablero o se superpone
     */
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
    /** Dispara a una coordenada y actualiza el barco impactado.
     * @param row fila objetivo
     * @param col columna objetivo
     * @return resultado del disparo
     */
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
    /** Cuenta los barcos hundidos.
     * @return número de barcos hundidos
     */
    public int sunkCount() { return (int)ships.stream().filter(Ship::isSunk).count(); }
    /** Comprueba si todos los barcos del tablero fueron hundidos.
     * @return {@code true} si la flota está completa y hundida
     */
    public boolean allSunk() { return !ships.isEmpty() && sunkCount()==ships.size(); }
}
