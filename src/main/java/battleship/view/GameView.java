package battleship.view;

import battleship.ai.FleetBuilder;
import battleship.controller.GameController;
import battleship.model.Board;
import battleship.model.CellState;
import battleship.model.GameState;
import battleship.model.Ship;
import battleship.model.ShotResult;
import battleship.persistence.SaveGameFacade;
import javafx.animation.PauseTransition;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.scene.Group;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Controlador de vista FXML para tableros, preparación y flujo visual de la partida. */
public final class GameView {
    @FXML private BorderPane root;
    @FXML private Label statusLabel;
    @FXML private Label phaseLabel;
    @FXML private Label fleetInfo;
    @FXML private TextField nickname;
    @FXML private RadioButton horizontal;
    @FXML private RadioButton vertical;
    @FXML private VBox shipList;
    @FXML private GridPane humanGrid;
    @FXML private GridPane computerGrid;
    @FXML private Button startButton;
    @FXML private Button revealButton;
    @FXML private Button newGameButton;

    private final ToggleGroup orientation = new ToggleGroup();
    private GameController controller;
    private SaveGameFacade saves;
    private Stage stage;
    private int selectedSize = 4;
    private String selectedName = "Portaaviones";
    private boolean verifyComputer;
    private final Map<String, Integer> fleetCounts = new HashMap<>();

    /** Inicializa los controles que el cargador FXML inyecta en esta vista. */
    @FXML private void initialize() {
        horizontal.setToggleGroup(orientation);
        vertical.setToggleGroup(orientation);
        horizontal.setSelected(true);
    }

    /** Conecta el controlador de dominio y la fachada de persistencia a esta vista.
     * @param gameController controlador de las reglas de juego
     * @param saveFacade fachada para cargar y guardar el estado
     * @param owner ventana principal de JavaFX
     */
    public void configure(GameController gameController, SaveGameFacade saveFacade, Stage owner) {
        controller = gameController;
        saves = saveFacade;
        stage = owner;
        nickname.textProperty().addListener((observable, oldValue, newValue) -> controller.updateNickname(newValue));
        startButton.setOnAction(event -> startGame());
        revealButton.setOnAction(event -> toggleVerification());
        newGameButton.setOnAction(event -> confirmNewGame());
        startButton.setMaxWidth(Double.MAX_VALUE);
        revealButton.setMaxWidth(Double.MAX_VALUE);
        newGameButton.setMaxWidth(Double.MAX_VALUE);
        buildFleetPalette();
        render();
    }

    /** Presenta la opción de continuar cuando hay una partida incompleta guardada.
     */
    public void startup() {
        GameState saved = saves.load();
        if (saved == null || saved.getPhase() == GameState.Phase.WON || saved.getPhase() == GameState.Phase.LOST) {
            controller.newGame(nickname.getText());
            render();
            return;
        }
        Alert prompt = new Alert(Alert.AlertType.CONFIRMATION,
                "Se encontró una partida sin terminar. ¿Deseas continuarla?", ButtonType.YES, ButtonType.NO);
        prompt.initOwner(stage);
        prompt.setTitle("Partida guardada");
        prompt.setHeaderText("Continuar o empezar de nuevo");
        Optional<ButtonType> answer = prompt.showAndWait();
        if (answer.isPresent() && answer.get() == ButtonType.YES) {
            try {
                controller.resume(saved);
                nickname.setText(saved.getNickname());
            } catch (RuntimeException exception) {
                controller.newGame(nickname.getText());
                showMessage("La partida guardada no se pudo restaurar; iniciamos una nueva.");
            }
        } else {
            controller.newGame(nickname.getText());
        }
        render();
        if (controller.state().getPhase() == GameState.Phase.PLAYING
                && controller.state().getTurn() == GameState.Turn.COMPUTER) scheduleComputerShot();
    }

    private void buildFleetPalette() {
        int[] sizes = FleetBuilder.standardSizes();
        String[] names = FleetBuilder.standardNames();
        shipList.getChildren().clear();
        fleetCounts.clear();
        for (int i = 0; i < sizes.length; i++) {
            final int size = sizes[i];
            final String name = names[i];
            fleetCounts.merge(name, 1, Integer::sum);
        }
        for (int i = 0; i < sizes.length; i++) {
            final int size = sizes[i];
            final String name = names[i];
            Button item = new Button("▰  " + name + "  ·  " + size);
            item.getStyleClass().add("fleet-ship");
            item.setUserData(name);
            item.setMaxWidth(Double.MAX_VALUE);
            item.setOnAction(event -> selectShip(name, size));
            item.setOnDragDetected(event -> {
                selectShip(name, size);
                Dragboard board = item.startDragAndDrop(TransferMode.COPY);
                ClipboardContent content = new ClipboardContent();
                content.putString(name);
                board.setContent(content);
                event.consume();
            });
            shipList.getChildren().add(item);
        }
    }

    private void selectShip(String name, int size) {
        if (remainingShipCount(name) == 0) {
            statusLabel.setText("Ya colocaste todos los barcos de tipo " + name + ".");
            return;
        }
        selectedName = name;
        selectedSize = size;
        statusLabel.setText("Seleccionado: " + name + " (" + size + " casillas). Elige una coordenada.");
    }

    private void startGame() {
        try {
            controller.updateNickname(nickname.getText());
            controller.startGame();
            render();
        } catch (RuntimeException exception) {
            showMessage(exception.getMessage());
        }
    }

    private void toggleVerification() {
        verifyComputer = !verifyComputer;
        revealButton.setText(verifyComputer ? "Ocultar tablero rival" : "Ver tablero rival");
        renderBoards();
    }

    private void confirmNewGame() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "La partida actual se reemplazará. ¿Iniciar una nueva?", ButtonType.YES, ButtonType.NO);
        confirm.initOwner(stage);
        confirm.setHeaderText("Nueva partida");
        if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            verifyComputer = false;
            controller.newGame(nickname.getText());
            render();
        }
    }

    private void render() {
        renderBoards();
        GameState state = controller.state();
        int placed = controller.placedShips();
        phaseLabel.setText(switch (state.getPhase()) {
            case PLACING -> "PREPARACIÓN";
            case PLAYING -> state.getTurn() == GameState.Turn.HUMAN ? "TU TURNO" : "TURNO DE LA MÁQUINA";
            case WON -> "VICTORIA";
            case LOST -> "FIN DE LA PARTIDA";
        });
        fleetInfo.setText("Tu flota: " + state.getHumanBoard().sunkCount() + "/10 hundidos  ·  Rival: "
                + state.getComputerBoard().sunkCount() + "/10 hundidos  ·  Barcos ubicados: " + placed + "/10");
        boolean placing = state.getPhase() == GameState.Phase.PLACING;
        for (Node item : shipList.getChildren()) {
            if (item instanceof Button button && button.getUserData() instanceof String name)
                button.setDisable(!placing || remainingShipCount(name) == 0);
        }
        startButton.setDisable(!placing || placed != 10);
        revealButton.setDisable(!placing);
        shipList.setDisable(!placing);
        horizontal.setDisable(!placing);
        vertical.setDisable(!placing);
        if (state.getPhase() == GameState.Phase.PLACING) {
            statusLabel.setText("Elige un barco, oriéntalo y haz clic o arrástralo a tu tablero.");
        } else if (state.getPhase() == GameState.Phase.WON) {
            statusLabel.setText("¡Ganaste! Hundiste toda la flota rival.");
        } else if (state.getPhase() == GameState.Phase.LOST) {
            statusLabel.setText("La máquina hundió tu flota. Puedes iniciar una nueva partida.");
        } else {
            statusLabel.setText("Disparos: jugador " + state.getHumanShots() + "  ·  máquina " + state.getComputerShots());
        }
    }

    private int remainingShipCount(String name) {
        int total = fleetCounts.getOrDefault(name, 0);
        long placed = controller.state().getHumanBoard().getShips().stream()
                .filter(ship -> ship.getName().equals(name)).count();
        return Math.max(0, total - (int) placed);
    }

    private void renderBoards() {
        fillGrid(humanGrid, true);
        fillGrid(computerGrid, false);
    }

    private void fillGrid(GridPane grid, boolean human) {
        grid.getChildren().clear();
        Board board = human ? controller.state().getHumanBoard() : controller.state().getComputerBoard();
        for (int col = 0; col < Board.SIZE; col++) {
            Label heading = new Label(String.valueOf((char) ('A' + col)));
            heading.getStyleClass().add("coordinate");
            grid.add(heading, col + 1, 0);
        }
        for (int row = 0; row < Board.SIZE; row++) {
            Label heading = new Label(Integer.toString(row + 1));
            heading.getStyleClass().add("coordinate");
            grid.add(heading, 0, row + 1);
            for (int col = 0; col < Board.SIZE; col++) {
                final int r = row, c = col;
                Button cell = new Button();
                cell.getStyleClass().add("board-cell");
                CellState state = board.getCell(row, col);
                boolean hideShip = !human && !verifyComputer && state == CellState.SHIP;
                cell.getStyleClass().add(hideShip ? "cell-empty" : "cell-" + state.name().toLowerCase());
                if (!hideShip) cell.setGraphic(cellGraphic(board, row, col, state));
                cell.setOnAction(event -> cellClicked(human, r, c));
                if (human && controller.state().getPhase() == GameState.Phase.PLACING) {
                    PseudoClass validPlacement = PseudoClass.getPseudoClass("valid-placement");
                    PseudoClass invalidPlacement = PseudoClass.getPseudoClass("invalid-placement");
                    cell.setOnMouseEntered(event -> {
                        Ship candidate = selectedShipAt(r, c);
                        boolean valid = candidate != null && board.canPlaceShip(candidate);
                        cell.pseudoClassStateChanged(validPlacement, valid);
                        cell.pseudoClassStateChanged(invalidPlacement, !valid);
                    });
                    cell.setOnMouseExited(event -> {
                        cell.pseudoClassStateChanged(validPlacement, false);
                        cell.pseudoClassStateChanged(invalidPlacement, false);
                    });
                    cell.setOnDragOver(event -> {
                        if (event.getGestureSource() != cell && event.getDragboard().hasString())
                            event.acceptTransferModes(TransferMode.COPY);
                        event.consume();
                    });
                    cell.setOnDragDropped(event -> {
                        boolean success = placeSelectedShip(r, c);
                        event.setDropCompleted(success);
                        event.consume();
                    });
                }
                grid.add(cell, col + 1, row + 1);
            }
        }
    }

    private Ship selectedShipAt(int row, int col) {
        if (remainingShipCount(selectedName) == 0) return null;
        List<int[]> cells = new ArrayList<>();
        for (int offset = 0; offset < selectedSize; offset++)
            cells.add(horizontal.isSelected() ? new int[]{row, col + offset} : new int[]{row + offset, col});
        return new Ship(selectedName, cells);
    }

    private Node cellGraphic(Board board, int row, int col, CellState state) {
        if (state == CellState.SHIP) {
            Ship ship = board.getShips().stream().filter(candidate -> candidate.occupies(row, col)).findFirst().orElse(null);
            if (ship == null) return null;
            return shipGlyph(ship);
        }
        if (state == CellState.MISS) {
            Line slash = new Line(-5, -5, 5, 5);
            Line backslash = new Line(-5, 5, 5, -5);
            slash.setStroke(Color.web("#ffbd58"));
            backslash.setStroke(Color.web("#ffbd58"));
            slash.setStrokeWidth(2.4);
            backslash.setStrokeWidth(2.4);
            return new Group(slash, backslash);
        }
        if (state == CellState.HIT) {
            Polygon impact = new Polygon(0, -7, 2, -2, 7, 0, 2, 2, 0, 7, -2, 2, -7, 0, -2, -2);
            impact.setFill(Color.WHITE);
            return impact;
        }
        if (state == CellState.SUNK) {
            Polygon explosion = new Polygon(0, -10, 3, -4, 9, -6, 5, 0, 10, 4, 3, 4, 1, 10, -2, 4, -9, 6, -5, 0, -10, -4, -3, -4);
            explosion.setFill(Color.WHITE);
            return explosion;
        }
        return null;
    }

    private Node shipGlyph(Ship ship) {
        Shape hull;
        if (ship.size() == 4) {
            hull = new Rectangle(15, 8, Color.WHITE);
        } else if (ship.size() == 3) {
            Ellipse submarine = new Ellipse(7, 4);
            submarine.setFill(Color.WHITE);
            hull = submarine;
        } else if (ship.size() == 2) {
            hull = new Polygon(-8, -3, 5, -3, 8, 0, 5, 3, -8, 3);
            hull.setFill(Color.WHITE);
        } else {
            hull = new Circle(4, Color.WHITE);
        }
        boolean horizontalShip = ship.getCells().size() < 2 || ship.getCells().get(0)[0] == ship.getCells().get(1)[0];
        if (!horizontalShip) hull.setRotate(90);
        return new Group(hull);
    }

    private void cellClicked(boolean human, int row, int col) {
        if (human && controller.state().getPhase() == GameState.Phase.PLACING) {
            placeSelectedShip(row, col);
            return;
        }
        if (!human && controller.state().getPhase() == GameState.Phase.PLAYING
                && controller.state().getTurn() == GameState.Turn.HUMAN) {
            try {
                ShotResult result = controller.humanShot(row, col);
                render();
                if (result == ShotResult.ALREADY_SHOT) showMessage("Esa casilla ya recibió un disparo.");
                else if (controller.state().getPhase() == GameState.Phase.WON) showMessage("¡Hundiste toda la flota rival!");
                else if (result == ShotResult.WATER) {
                    showMessage("Agua. Turno de la máquina.");
                    scheduleComputerShot();
                } else showMessage(result == ShotResult.SUNK ? "¡Hundido! Vuelves a disparar." : "¡Tocado! Vuelves a disparar.");
            } catch (RuntimeException exception) {
                showMessage(exception.getMessage());
            }
        }
    }

    private boolean placeSelectedShip(int row, int col) {
        try {
            controller.placeHumanShip(selectedName, selectedSize, row, col, horizontal.isSelected());
            render();
            return true;
        } catch (Exception exception) {
            showMessage(exception.getMessage());
            return false;
        }
    }

    private void scheduleComputerShot() {
        PauseTransition pause = new PauseTransition(Duration.millis(550));
        pause.setOnFinished(event -> {
            if (controller.state().getPhase() != GameState.Phase.PLAYING
                    || controller.state().getTurn() != GameState.Turn.COMPUTER) return;
            ShotResult result = controller.computerShot();
            render();
            if (controller.state().getPhase() == GameState.Phase.LOST) showMessage("La máquina hundió tu flota.");
            else if (result == ShotResult.WATER) showMessage("La máquina falló. Tu turno.");
            else showMessage(result == ShotResult.SUNK ? "La máquina hundió un barco." : "La máquina te tocó.");
            if (controller.state().getPhase() == GameState.Phase.PLAYING
                    && controller.state().getTurn() == GameState.Turn.COMPUTER) scheduleComputerShot();
        });
        pause.play();
    }

    private void showMessage(String message) {
        statusLabel.setText(message == null ? "Ocurrió un error inesperado." : message);
    }
}
