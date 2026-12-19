package battleship.ai;

import battleship.model.Board;
import java.util.Optional;

/** Strategy de selección de la siguiente casilla que dispara la máquina. */
public interface ShotStrategy {
    /** Elige una coordenada no disparada del tablero objetivo.
     * @param target tablero rival que recibirá el disparo
     * @return coordenada fila-columna o vacío cuando no hay movimientos
     */
    Optional<int[]> chooseShot(Board target);
}
