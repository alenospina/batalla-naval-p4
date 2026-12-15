package battleship.ai;

import battleship.model.Board;
import java.util.Optional;

/** Strategy de selección de la siguiente casilla que dispara la máquina. */
public interface ShotStrategy { Optional<int[]> chooseShot(Board target); }