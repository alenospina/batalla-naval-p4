package battleship.controller;

import battleship.ai.FleetBuilder;
import battleship.ai.RandomShotStrategy;
import battleship.ai.ShotStrategy;
import battleship.model.*;
import battleship.persistence.SaveGameFacade;
import java.util.ArrayList;
import java.util.List;

/** Controla reglas, turnos, colocación, IA y guardado automático. */
public final class GameController {
    public static final class GameStateException extends RuntimeException {
        public GameStateException(String message) { super(message); }
    }
    private final SaveGameFacade saves;
    private final ShotStrategy strategy=new RandomShotStrategy();
    private GameState state=new GameState();
    public GameController(SaveGameFacade saves) { this.saves=saves; }
    public GameState state() { return state; }
    public int placedShips() { return state.getHumanBoard().getShips().size(); }
    public void updateNickname(String nickname) {
        if(nickname!=null && !nickname.isBlank()) state.setNickname(nickname.strip());
    }
    public void newGame(String nickname) {
        state=new GameState();
        state.setNickname(nickname==null||nickname.isBlank()?"Almirante":nickname.strip());
        state.setComputerBoard(new FleetBuilder().buildRandom());
        saves.save(state);
    }
    public void resume(GameState saved) {
        if(saved==null || saved.getPhase()==GameState.Phase.WON || saved.getPhase()==GameState.Phase.LOST)
            throw new GameStateException("No hay una partida incompleta para continuar.");
        state=saved;
    }
    public void placeHumanShip(String name,int size,int row,int col,boolean horizontal) throws PlacementException {
        if(state.getPhase()!=GameState.Phase.PLACING) throw new GameStateException("La colocación ya terminó.");
        int[] sizes=FleetBuilder.standardSizes(); String[] names=FleetBuilder.standardNames();
        long required=0, already=state.getHumanBoard().getShips().stream()
                .filter(ship->ship.getName().equals(name) && ship.size()==size).count();
        for(int i=0;i<sizes.length;i++) if(names[i].equals(name) && sizes[i]==size) required++;
        if(required==0 || already>=required) throw new GameStateException("Ese tipo de barco ya está completo.");
        List<int[]> cells=new ArrayList<>();
        for(int n=0;n<size;n++) cells.add(horizontal?new int[]{row,col+n}:new int[]{row+n,col});
        state.getHumanBoard().placeShip(new Ship(name,cells));
        saves.save(state);
    }
    public void startGame() {
        if(placedShips()!=10) throw new GameStateException("Debes colocar los 10 barcos antes de iniciar.");
        state.setPhase(GameState.Phase.PLAYING); saves.save(state);
    }
    /** Dispara; tras agua, la máquina conserva el turno hasta fallar. */
    public ShotResult humanShot(int row,int col) {
        requirePlaying();
        ShotResult result=state.getComputerBoard().shoot(row,col);
        if(result==ShotResult.ALREADY_SHOT) return result;
        state.countHumanShot();
        if(state.getComputerBoard().allSunk()) state.setPhase(GameState.Phase.WON);
        else if(result==ShotResult.WATER) computerTurn();
        saves.save(state);
        return result;
    }
    private void computerTurn() {
        ShotResult result;
        do {
            int[] cell=strategy.chooseShot(state.getHumanBoard()).orElse(null);
            if(cell==null) break;
            result=state.getHumanBoard().shoot(cell[0],cell[1]);
            if(result==ShotResult.ALREADY_SHOT) continue;
            state.countComputerShot();
            if(state.getHumanBoard().allSunk()) { state.setPhase(GameState.Phase.LOST); break; }
            saves.save(state);
        } while(result==ShotResult.HIT || result==ShotResult.SUNK);
    }
    private void requirePlaying() {
        if(state.getPhase()!=GameState.Phase.PLAYING) throw new GameStateException("La partida no está en curso.");
    }
}