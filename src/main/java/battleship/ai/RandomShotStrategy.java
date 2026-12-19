package battleship.ai;

import battleship.model.Board;
import battleship.model.CellState;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/** Selecciona de forma aleatoria una casilla que aún no haya recibido disparos. */
public final class RandomShotStrategy implements ShotStrategy {
    /** @param target tablero de la persona que recibirá el disparo */
    @Override public Optional<int[]> chooseShot(Board target) {
        List<int[]> available=new ArrayList<>();
        for(int r=0;r<Board.SIZE;r++) for(int c=0;c<Board.SIZE;c++) {
            CellState s=target.getCell(r,c);
            if(s==CellState.EMPTY || s==CellState.SHIP) available.add(new int[]{r,c});
        }
        if(available.isEmpty()) return Optional.empty();
        return Optional.of(available.get(ThreadLocalRandom.current().nextInt(available.size())));
    }
}
