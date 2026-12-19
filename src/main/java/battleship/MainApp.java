package battleship;

import battleship.controller.GameController;
import battleship.persistence.SaveGameFacade;
import battleship.view.GameView;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/** Punto de entrada de la aplicación JavaFX. */
public final class MainApp extends Application {
    /** Carga FXML, conecta MVC y muestra la ventana principal.
     * @param stage ventana principal provista por JavaFX
     * @throws IOException si no se puede cargar el recurso FXML
     */
    @Override public void start(Stage stage) throws IOException {
        var saves = new SaveGameFacade();
        var controller = new GameController(saves);
        FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/battleship/view/game-view.fxml"));
        Parent root = loader.load();
        GameView view = loader.getController();
        view.configure(controller, saves, stage);
        stage.setTitle("Batalla Naval | Flota del Caribe");
        stage.setMinWidth(1080);
        stage.setMinHeight(760);
        stage.setScene(new Scene(root, 1240, 820));
        stage.show();
        view.startup();
    }
    /** Inicia el ciclo de vida de JavaFX.
     * @param args argumentos de línea de comandos
     */
    public static void main(String[] args) { launch(args); }
}
