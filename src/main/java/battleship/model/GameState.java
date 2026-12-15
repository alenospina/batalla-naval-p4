package battleship.model;

import java.io.Serializable;

/** Estado serializable de una partida, incluidos tableros, turno y fase. */
public final class GameState implements Serializable {
    private static final long serialVersionUID = 1L;
    public enum Phase { PLACING, PLAYING, WON, LOST }
    private Board humanBoard = new Board();
    private Board computerBoard = new Board();
    private Phase phase = Phase.PLACING;
    private String nickname = "Almirante";
    private int humanShots, computerShots;
    public Board getHumanBoard() { return humanBoard; }
    public Board getComputerBoard() { return computerBoard; }
    public void setComputerBoard(Board board) { this.computerBoard=board; }
    public Phase getPhase() { return phase; }
    public void setPhase(Phase phase) { this.phase=phase; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname=nickname; }
    public int getHumanShots() { return humanShots; }
    public void countHumanShot() { humanShots++; }
    public int getComputerShots() { return computerShots; }
    public void countComputerShot() { computerShots++; }
}