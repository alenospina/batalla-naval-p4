package battleship.model;

import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.List;

/** Estado serializable de una partida, incluidos tableros, turno y fase. */
public final class GameState implements Serializable {
    private static final long serialVersionUID = 1L;
    public enum Phase { PLACING, PLAYING, WON, LOST }
    public enum Turn { HUMAN, COMPUTER }
    private Board humanBoard = new Board();
    private Board computerBoard = new Board();
    private Phase phase = Phase.PLACING;
    private Turn turn = Turn.HUMAN;
    private final ArrayDeque<String> history = new ArrayDeque<>();
    private String nickname = "Almirante";
    private int humanShots, computerShots;
    public Board getHumanBoard() { return humanBoard; }
    public Board getComputerBoard() { return computerBoard; }
    public void setComputerBoard(Board board) { this.computerBoard=board; }
    public Phase getPhase() { return phase; }
    public void setPhase(Phase phase) { this.phase=phase; }
    public Turn getTurn() { return turn; }
    public void setTurn(Turn turn) { this.turn=turn; }
    public void recordMove(String move) { if(history.size()>=100) history.removeFirst(); history.addLast(move); }
    public List<String> getHistory() { return List.copyOf(history); }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname=nickname; }
    public int getHumanShots() { return humanShots; }
    public void countHumanShot() { humanShots++; }
    public int getComputerShots() { return computerShots; }
    public void countComputerShot() { computerShots++; }
}