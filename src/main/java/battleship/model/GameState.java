package battleship.model;

import java.io.Serializable;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.util.ArrayDeque;
import java.util.List;

/** Modelo serializable con tableros, fase, turno e historial de la partida. */
public final class GameState implements Serializable {
    private static final long serialVersionUID = 1L;
    /** Fases por las que pasa una partida. */
    public enum Phase { PLACING, PLAYING, WON, LOST }
    /** Participante que debe disparar a continuación. */
    public enum Turn { HUMAN, COMPUTER }
    private Board humanBoard = new Board();
    private Board computerBoard = new Board();
    private Phase phase = Phase.PLACING;
    private Turn turn = Turn.HUMAN;
    private ArrayDeque<String> history = new ArrayDeque<>();
    private String nickname = "Almirante";
    private int humanShots, computerShots;
    /** @return tablero del jugador humano */
    public Board getHumanBoard() { return humanBoard; }
    /** @return tablero de la máquina */
    public Board getComputerBoard() { return computerBoard; }
    /** @param board nuevo tablero de la máquina */
    public void setComputerBoard(Board board) { this.computerBoard=board; }
    /** @return fase actual de la partida */
    public Phase getPhase() { return phase; }
    /** @param phase fase nueva */
    public void setPhase(Phase phase) { this.phase=phase; }
    /** @return jugador que debe realizar el siguiente disparo */
    public Turn getTurn() { return turn; }
    /** @param turn turno siguiente */
    public void setTurn(Turn turn) { this.turn=turn; }
    /** Registra una jugada y mantiene como máximo las últimas cien.
     * @param move descripción de la jugada
     */
    public void recordMove(String move) { if(history.size()>=100) history.removeFirst(); history.addLast(move); }
    /** @return historial inmutable de jugadas recientes */
    public List<String> getHistory() { return List.copyOf(history); }
    /** @return nickname del jugador */
    public String getNickname() { return nickname; }
    /** @param nickname nombre que se mostrará en la partida */
    public void setNickname(String nickname) { this.nickname=nickname; }
    /** @return cantidad de disparos humanos registrados */
    public int getHumanShots() { return humanShots; }
    /** Incrementa el contador de disparos humanos. */
    public void countHumanShot() { humanShots++; }
    /** @return cantidad de disparos de la máquina registrados */
    public int getComputerShots() { return computerShots; }
    /** Incrementa el contador de disparos de la máquina. */
    public void countComputerShot() { computerShots++; }

    /** Completa campos añadidos en versiones posteriores del formato serializado.
     * @param input flujo de deserialización
     * @throws IOException si el estado no se puede leer
     * @throws ClassNotFoundException si el flujo contiene una clase desconocida
     */
    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        input.defaultReadObject();
        if (turn == null) turn = Turn.HUMAN;
        if (history == null) history = new ArrayDeque<>();
    }
}
