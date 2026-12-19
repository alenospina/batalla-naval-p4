package battleship.persistence;

import battleship.model.GameState;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/** Facade para cargar/guardar partida serializada y perfil plano. */
public final class SaveGameFacade {
    private final Path directory=Path.of("data");
    private final Path stateFile=directory.resolve("partida.ser");
    private final Path profileFile=directory.resolve("perfil.txt");
    /** Comprueba si existe un estado serializado.
     * @return {@code true} si hay un archivo de partida
     */
    public boolean hasSave() { return Files.isRegularFile(stateFile); }
    /** Recupera el último estado válido.
     * @return estado cargado o {@code null} si no existe o no se puede leer
     */
    public GameState load() {
        if(!hasSave()) return null;
        try(ObjectInputStream in=new ObjectInputStream(Files.newInputStream(stateFile))) {
            Object value=in.readObject();
            return value instanceof GameState state?state:null;
        } catch(IOException | ClassNotFoundException | RuntimeException e) {
            return null;
        }
    }
    /** Guarda primero en temporal y reemplaza para evitar archivos incompletos. */
    /** Escribe el estado binario y el perfil legible por texto.
     * @param state partida que se guardará
     * @throws IllegalStateException si falla la escritura
     */
    public void save(GameState state) {
        try {
            Files.createDirectories(directory);
            Path temp=directory.resolve("partida.ser.tmp");
            try(ObjectOutputStream out=new ObjectOutputStream(Files.newOutputStream(temp))) { out.writeObject(state); }
            try { Files.move(temp,stateFile,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
            catch(AtomicMoveNotSupportedException e) { Files.move(temp,stateFile,StandardCopyOption.REPLACE_EXISTING); }
            String profile="nickname="+state.getNickname()+System.lineSeparator()
                    +"barcos_hundidos_jugador="+state.getHumanBoard().sunkCount()+System.lineSeparator()
                    +"barcos_hundidos_maquina="+state.getComputerBoard().sunkCount()+System.lineSeparator()
                    +"estado_partida="+state.getPhase().name()+System.lineSeparator()
                    +"turno_actual="+state.getTurn().name()+System.lineSeparator();
            Files.writeString(profileFile,profile,StandardCharsets.UTF_8,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);
        } catch(IOException e) { throw new IllegalStateException("No se pudo guardar la partida.",e); }
    }
}
