package battleship;

import battleship.controller.GameController;
import battleship.persistence.SaveGameFacade;
import battleship.view.GameView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Punto de entrada de la aplicación JavaFX. */
public final class MainApp extends Application {
    @Override public void start(Stage stage) {
        var saves = new SaveGameFacade();
        var controller = new GameController(saves);
        var view = new GameView(controller, saves);
        stage.setTitle("Batalla Naval | Flota del Caribe");
        stage.setMinWidth(1080);
        stage.setMinHeight(700);
        stage.setScene(new Scene(view.root(), 1240, 820));
        stage.show();
        view.askResume(stage);
    }
    public static void main(String[] args) { launch(args); }
}