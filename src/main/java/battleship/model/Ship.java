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
    /** Crea un barco con las posiciones indicadas.
     * @param name nombre visible del tipo de barco
     * @param cells coordenadas ocupadas en formato {@code [fila, columna]}
     */
    public Ship(String name, List<int[]> cells) {
        this.name = name;
        this.cells = new ArrayList<>();
        for (int[] p : cells) this.cells.add(new int[]{p[0], p[1]});
    }
    /** Obtiene el nombre del barco.
     * @return nombre del tipo de barco
     */
    public String getName() { return name; }
    /** Obtiene una copia profunda de las coordenadas del barco.
     * @return coordenadas ocupadas
     */
    public List<int[]> getCells() {
        List<int[]> copy = new ArrayList<>();
        for (int[] p : cells) copy.add(new int[]{p[0], p[1]});
        return copy;
    }
    /** Indica si el barco ocupa una coordenada.
     * @param row fila consultada
     * @param col columna consultada
     * @return {@code true} si el barco ocupa la casilla
     */
    public boolean occupies(int row, int col) {
        return cells.stream().anyMatch(p -> p[0] == row && p[1] == col);
    }
    /** Registra un impacto en una parte aún intacta.
     */
    public void registerHit() { if (!isSunk()) hits++; }
    /** Comprueba si todas las partes del barco fueron impactadas.
     * @return {@code true} cuando el barco está hundido
     */
    public boolean isSunk() { return hits >= cells.size(); }
    /** Obtiene la longitud del barco.
     * @return cantidad de casillas ocupadas
     */
    public int size() { return cells.size(); }
}
