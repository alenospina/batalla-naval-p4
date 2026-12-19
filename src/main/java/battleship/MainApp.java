package battleship;

import battleship.controller.GameController;
import battleship.persistence.SaveGameFacade;
import battleship.view.GameView;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;

/** Punto de entrada de la aplicación JavaFX. */
public final class MainApp extends Application {
    /** Carga FXML, conecta MVC y muestra la ventana principal ajustada al área visible.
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

        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        double maxVisibleWidth = Math.max(820, screen.getWidth() - 24);
        double maxVisibleHeight = Math.max(540, screen.getHeight() - 48);
        double width = Math.min(1080, maxVisibleWidth);
        double height = Math.min(630, maxVisibleHeight);
        stage.setTitle("Batalla Naval | Flota del Caribe");
        stage.setMinWidth(Math.min(980, maxVisibleWidth));
        stage.setMinHeight(Math.min(560, maxVisibleHeight));
        stage.setScene(new Scene(root, width, height));
        stage.setX(screen.getMinX() + Math.max(0, (screen.getWidth() - width) / 2.0));
        stage.setY(screen.getMinY() + Math.max(0, (screen.getHeight() - height) / 2.0));
        stage.show();
        view.startup();
    }
    /** Inicia el ciclo de vida de JavaFX.
     * @param args argumentos de línea de comandos
     */
    public static void main(String[] args) { launch(args); }
}
