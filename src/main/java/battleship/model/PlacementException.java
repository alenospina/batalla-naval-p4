package battleship.model;

/** Error comprobado cuando un barco no puede ocupar la ubicación solicitada. */
public class PlacementException extends Exception {
    public PlacementException(String message) { super(message); }
}