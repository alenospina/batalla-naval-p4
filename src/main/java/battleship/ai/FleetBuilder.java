package battleship.ai;

import battleship.model.Board;
import battleship.model.PlacementException;
import battleship.model.Ship;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Builder creacional para crear y ubicar la flota estándar sin colisiones. */
public final class FleetBuilder {
    private static final int[] SIZES={4,3,3,2,2,2,1,1,1,1};
    private static final String[] NAMES={"Portaaviones","Submarino","Submarino","Destructor","Destructor","Destructor","Fragata","Fragata","Fragata","Fragata"};
    /** Construye y ubica una flota completa en posiciones aleatorias.
     * @return tablero con la flota estándar
     */
    public Board buildRandom() {
        Board board=new Board();
        for(int i=0;i<SIZES.length;i++) {
            boolean placed=false;
            while(!placed) {
                int row=ThreadLocalRandom.current().nextInt(Board.SIZE);
                int col=ThreadLocalRandom.current().nextInt(Board.SIZE);
                boolean horizontal=ThreadLocalRandom.current().nextBoolean();
                List<int[]> cells=new ArrayList<>();
                for(int n=0;n<SIZES[i];n++) cells.add(horizontal?new int[]{row,col+n}:new int[]{row+n,col});
                try { board.placeShip(new Ship(NAMES[i],cells)); placed=true; }
                catch(PlacementException ignored) { }
            }
        }
        return board;
    }
    /** @return longitudes requeridas para los diez barcos */
    public static int[] standardSizes() { return SIZES.clone(); }
    /** @return nombres alineados con las longitudes estándar */
    public static String[] standardNames() { return NAMES.clone(); }
}
