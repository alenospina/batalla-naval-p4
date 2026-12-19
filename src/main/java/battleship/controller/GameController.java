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
    /** Error no comprobado para acciones incompatibles con la fase o el turno.
     */
    public static final class GameStateException extends RuntimeException {
        /** @param message descripción de la acción no permitida */
        public GameStateException(String message) { super(message); }
    }
    private final SaveGameFacade saves;
    private final ShotStrategy strategy=new RandomShotStrategy();
    private GameState state=new GameState();
    /** Crea el controlador con acceso a la persistencia.
     * @param saves fachada de guardado y recuperación
     */
    public GameController(SaveGameFacade saves) { this.saves=saves; }
    /** @return estado vigente de la partida */
    public GameState state() { return state; }
    /** @return cantidad de barcos humanos colocados */
    public int placedShips() { return state.getHumanBoard().getShips().size(); }
    /** Actualiza el nickname del perfil.
     * @param nickname nuevo nombre del jugador
     */
    public void updateNickname(String nickname) {
        if(nickname!=null && !nickname.isBlank()) state.setNickname(nickname.strip());
    }
    /** Reemplaza el estado con una partida nueva y genera el tablero rival.
     * @param nickname nombre del jugador
     */
    public void newGame(String nickname) {
        state=new GameState();
        state.setNickname(nickname==null||nickname.isBlank()?"Almirante":nickname.strip());
        state.setComputerBoard(new FleetBuilder().buildRandom());
        saves.save(state);
    }
    /** Restaura una partida incompleta y válida.
     * @param saved estado deserializado
     * @throws GameStateException si la partida ya terminó o está incompleta
     */
    public void resume(GameState saved) {
        if(saved==null || saved.getPhase()==GameState.Phase.WON || saved.getPhase()==GameState.Phase.LOST)
            throw new GameStateException("No hay una partida incompleta para continuar.");
        if (saved.getComputerBoard() == null
                || (saved.getPhase() == GameState.Phase.PLAYING && saved.getComputerBoard().getShips().isEmpty()))
            throw new GameStateException("La partida guardada no contiene la flota rival y no se puede reanudar.");
        if (saved.getComputerBoard().getShips().isEmpty())
            saved.setComputerBoard(new FleetBuilder().buildRandom());
        state=saved;
        saves.save(state);
    }
    /** Coloca el barco seleccionado y persiste el nuevo estado.
     * @param name tipo de barco escogido en la interfaz
     * @param size longitud del barco
     * @param row fila inicial
     * @param col columna inicial
     * @param horizontal {@code true} para horizontal; {@code false} para vertical
     * @throws PlacementException si la ubicación se sale del tablero o se superpone
     * @throws GameStateException si no está en preparación o ya no quedan barcos de ese tipo
     */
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
    /** Inicia la batalla cuando la flota humana está completa. */
    public void startGame() {
        if(placedShips()!=10) throw new GameStateException("Debes colocar los 10 barcos antes de iniciar.");
        state.setPhase(GameState.Phase.PLAYING); saves.save(state);
    }
    /** Registra un disparo humano; un acierto mantiene el turno del jugador. */
    /** Registra el disparo humano y conserva o cambia el turno según el resultado.
     * @param row fila objetivo
     * @param col columna objetivo
     * @return resultado del disparo
     * @throws GameStateException si no es el turno humano
     */
    public ShotResult humanShot(int row,int col) {
        requirePlaying();
        if(state.getTurn()!=GameState.Turn.HUMAN) throw new GameStateException("Es el turno de la máquina.");
        ShotResult result=state.getComputerBoard().shoot(row,col);
        if(result==ShotResult.ALREADY_SHOT) return result;
        state.countHumanShot();
        state.recordMove("Jugador: "+row+","+col+" -> "+result);
        if(state.getComputerBoard().allSunk()) state.setPhase(GameState.Phase.WON);
        else if(result==ShotResult.WATER) state.setTurn(GameState.Turn.COMPUTER);
        saves.save(state);
        return result;
    }
    /** Ejecuta un único disparo de la máquina para permitir animar cada movimiento. */
    /** Ejecuta un disparo de la máquina.
     * @return resultado del disparo automático
     * @throws GameStateException si no es el turno de la máquina
     */
    public ShotResult computerShot() {
        requirePlaying();
        if(state.getTurn()!=GameState.Turn.COMPUTER) throw new GameStateException("No es el turno de la máquina.");
        int[] cell=strategy.chooseShot(state.getHumanBoard()).orElse(null);
        if(cell==null) {
            state.setPhase(GameState.Phase.LOST);
            saves.save(state);
            return ShotResult.ALREADY_SHOT;
        }
        ShotResult result=state.getHumanBoard().shoot(cell[0],cell[1]);
        if(result==ShotResult.ALREADY_SHOT) return result;
        state.countComputerShot();
        state.recordMove("Máquina: "+cell[0]+","+cell[1]+" -> "+result);
        if(state.getHumanBoard().allSunk()) state.setPhase(GameState.Phase.LOST);
        else if(result==ShotResult.WATER) state.setTurn(GameState.Turn.HUMAN);
        saves.save(state);
        return result;
    }
    private void requirePlaying() {
        if(state.getPhase()!=GameState.Phase.PLAYING) throw new GameStateException("La partida no está en curso.");
    }
}
