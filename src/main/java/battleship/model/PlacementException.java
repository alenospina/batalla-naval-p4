package battleship.model;

/** Error comprobado cuando un barco no puede ocupar la ubicación solicitada. */
public class PlacementException extends Exception {
    /** Crea una excepción con un mensaje de validación.
     * @param message explicación que puede mostrarse en la interfaz
     */
    public PlacementException(String message) { super(message); }
}
