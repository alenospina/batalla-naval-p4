package battleship.view;

import battleship.ai.FleetBuilder;
import battleship.controller.GameController;
import battleship.model.Board;
import battleship.model.CellState;
import battleship.model.GameState;
import battleship.model.Ship;
import battleship.model.ShotResult;
import battleship.persistence.SaveGameFacade;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.Group;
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
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Controlador de vista FXML para pantalla inicial, marcador, tableros y cierre animado. */
public final class GameView {
    @FXML private VBox playerScoreBox;
    @FXML private VBox computerScoreBox;
    @FXML private Label playerScoreTitle;
    @FXML private Label playerSunkValue;
    @FXML private Label computerSunkValue;
    @FXML private Label leaderBadge;
    @FXML private Label shotsSummary;
    @FXML private Button rulesButton;
    @FXML private Label statusLabel;
    @FXML private Label phaseLabel;
    @FXML private Label fleetInfo;
    @FXML private TextField nickname;
    @FXML private RadioButton horizontal;
    @FXML private RadioButton vertical;
    @FXML private VBox shipList;
    @FXML private HBox boardsBox;
    @FXML private GridPane humanGrid;
    @FXML private GridPane computerGrid;
    @FXML private StackPane endGameOverlay;
    @FXML private VBox endGameCard;
    @FXML private StackPane endGameIconBox;
    @FXML private Label endGameTitle;
    @FXML private Label endGameSubtitle;
    @FXML private Label endGameStats;
    @FXML private Button playAgainButton;
    @FXML private Button inspectBoardButton;
    @FXML private Button startButton;
    @FXML private Button revealButton;
    @FXML private Button newGameButton;
    @FXML private StackPane welcomeOverlay;
    @FXML private VBox welcomeCard;
    @FXML private HBox savedGameBanner;
    @FXML private Label savedGameInfo;
    @FXML private HBox welcomeNameBox;
    @FXML private TextField welcomeNickname;
    @FXML private Button welcomeContinueButton;
    @FXML private Button welcomePlayButton;
    @FXML private Button welcomeBackButton;

    private record ShipEntry(String name, int size, int indexInType) { }

    private final ToggleGroup orientation = new ToggleGroup();
    private final Map<String, Integer> fleetCounts = new HashMap<>();
    private GameController controller;
    private SaveGameFacade saves;
    private Stage stage;
    private GameState pendingSavedGame;
    private int selectedSize = 4;
    private String selectedName = "Portaaviones";
    private boolean verifyComputer;
    private boolean syncingNickname;
    private boolean endOverlayDismissed;
    private GameState.Phase lastRenderedPhase = GameState.Phase.PLACING;
    private PauseTransition computerShotPause;
    private Animation endOverlayAnimation;
    private Animation emblemPulse;

    /** Inicializa los controles inyectados por el cargador FXML. */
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
        nickname.textProperty().addListener((observable, oldValue, newValue) -> syncNicknameFrom(nickname, newValue));
        welcomeNickname.textProperty().addListener((observable, oldValue, newValue) -> syncNicknameFrom(welcomeNickname, newValue));
        startButton.setOnAction(event -> startGame());
        revealButton.setOnAction(event -> toggleVerification());
        newGameButton.setOnAction(event -> confirmNewGame());
        rulesButton.setOnAction(event -> showRulesOverlay());
        playAgainButton.setOnAction(event -> startFreshGame());
        inspectBoardButton.setOnAction(event -> dismissEndOverlayToInspect());
        welcomeContinueButton.setOnAction(event -> continueSavedFromWelcome());
        welcomePlayButton.setOnAction(event -> startNewFromWelcome());
        welcomeBackButton.setOnAction(event -> hideWelcomeOverlay(null));
        startButton.setMaxWidth(Double.MAX_VALUE);
        buildFleetPalette();
        render();
    }

    /** Prepara la interfaz inicial explicativa y detecta si existe una partida sin terminar. */
    public void startup() {
        GameState saved = saves.load();
        boolean resumable = saved != null
                && saved.getPhase() != GameState.Phase.WON
                && saved.getPhase() != GameState.Phase.LOST;
        pendingSavedGame = resumable ? saved : null;
        if (saved != null && saved.getNickname() != null && !saved.getNickname().isBlank()) {
            setBothNicknames(saved.getNickname());
        }
        configureStartupWelcome(resumable);
        showWelcomeOverlay();
    }

    private void configureStartupWelcome(boolean resumable) {
        welcomeNameBox.setVisible(true);
        welcomeNameBox.setManaged(true);
        welcomeBackButton.setVisible(false);
        welcomeBackButton.setManaged(false);
        welcomePlayButton.setVisible(true);
        welcomePlayButton.setManaged(true);
        welcomePlayButton.getStyleClass().removeAll("primary-button", "ghost-button");
        if (resumable && pendingSavedGame != null) {
            String phaseText = pendingSavedGame.getPhase() == GameState.Phase.PLACING
                    ? "Preparación (" + pendingSavedGame.getHumanBoard().getShips().size() + "/10 barcos)"
                    : "En combate (Tú " + pendingSavedGame.getComputerBoard().sunkCount()
                    + "/10 vs Máquina " + pendingSavedGame.getHumanBoard().sunkCount() + "/10)";
            savedGameInfo.setText("Capitán " + pendingSavedGame.getNickname() + " · " + phaseText);
            savedGameBanner.setVisible(true);
            savedGameBanner.setManaged(true);
            welcomeContinueButton.setVisible(true);
            welcomeContinueButton.setManaged(true);
            welcomePlayButton.setText("NUEVA PARTIDA");
            welcomePlayButton.getStyleClass().add("ghost-button");
        } else {
            savedGameBanner.setVisible(false);
            savedGameBanner.setManaged(false);
            welcomeContinueButton.setVisible(false);
            welcomeContinueButton.setManaged(false);
            welcomePlayButton.setText("IR AL TABLERO");
            welcomePlayButton.getStyleClass().add("primary-button");
        }
    }

    private void showRulesOverlay() {
        savedGameBanner.setVisible(false);
        savedGameBanner.setManaged(false);
        welcomeNameBox.setVisible(false);
        welcomeNameBox.setManaged(false);
        welcomeContinueButton.setVisible(false);
        welcomeContinueButton.setManaged(false);
        welcomePlayButton.setVisible(false);
        welcomePlayButton.setManaged(false);
        welcomeBackButton.setVisible(true);
        welcomeBackButton.setManaged(true);
        showWelcomeOverlay();
    }

    private void showWelcomeOverlay() {
        welcomeOverlay.setVisible(true);
        welcomeOverlay.setManaged(true);
        welcomeOverlay.setOpacity(0);
        welcomeCard.setScaleX(0.95);
        welcomeCard.setScaleY(0.95);
        FadeTransition fade = new FadeTransition(Duration.millis(240), welcomeOverlay);
        fade.setFromValue(0);
        fade.setToValue(1);
        ScaleTransition scale = new ScaleTransition(Duration.millis(240), welcomeCard);
        scale.setFromX(0.95);
        scale.setFromY(0.95);
        scale.setToX(1);
        scale.setToY(1);
        scale.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(fade, scale).play();
    }

    private void hideWelcomeOverlay(Runnable afterHidden) {
        FadeTransition fade = new FadeTransition(Duration.millis(220), welcomeOverlay);
        fade.setFromValue(welcomeOverlay.getOpacity());
        fade.setToValue(0);
        fade.setOnFinished(event -> {
            welcomeOverlay.setVisible(false);
            welcomeOverlay.setManaged(false);
            if (afterHidden != null) afterHidden.run();
        });
        fade.play();
    }

    private void continueSavedFromWelcome() {
        GameState saved = pendingSavedGame;
        pendingSavedGame = null;
        if (saved == null) {
            startNewFromWelcome();
            return;
        }
        try {
            controller.resume(saved);
            setBothNicknames(controller.state().getNickname());
        } catch (RuntimeException exception) {
            controller.newGame(activeNickname());
            showMessage("La partida guardada no se pudo restaurar; iniciamos una nueva.");
        }
        verifyComputer = false;
        endOverlayDismissed = false;
        selectFirstAvailableShip();
        render();
        hideWelcomeOverlay(() -> {
            if (controller.state().getPhase() == GameState.Phase.PLAYING
                    && controller.state().getTurn() == GameState.Turn.COMPUTER) {
                scheduleComputerShot();
            }
        });
    }

    private void startNewFromWelcome() {
        pendingSavedGame = null;
        startFreshGame();
        hideWelcomeOverlay(null);
    }

    private void syncNicknameFrom(TextField source, String newValue) {
        if (syncingNickname) return;
        syncingNickname = true;
        try {
            if (source == nickname && !welcomeNickname.getText().equals(newValue)) {
                welcomeNickname.setText(newValue);
            } else if (source == welcomeNickname && !nickname.getText().equals(newValue)) {
                nickname.setText(newValue);
            }
            if (controller != null) {
                controller.updateNickname(newValue);
                updateScoreboard(controller.state());
            }
        } finally {
            syncingNickname = false;
        }
    }

    private void setBothNicknames(String value) {
        syncingNickname = true;
        try {
            String safe = value == null || value.isBlank() ? "Almirante" : value.strip();
            nickname.setText(safe);
            welcomeNickname.setText(safe);
        } finally {
            syncingNickname = false;
        }
    }

    private String activeNickname() {
        String text = welcomeNickname.getText();
        if (text == null || text.isBlank()) text = nickname.getText();
        return text == null || text.isBlank() ? "Almirante" : text.strip();
    }

    private void buildFleetPalette() {
        int[] sizes = FleetBuilder.standardSizes();
        String[] names = FleetBuilder.standardNames();
        shipList.getChildren().clear();
        fleetCounts.clear();
        Map<String, Integer> seen = new HashMap<>();
        for (int i = 0; i < sizes.length; i++) {
            fleetCounts.merge(names[i], 1, Integer::sum);
        }
        for (int i = 0; i < sizes.length; i++) {
            final int size = sizes[i];
            final String name = names[i];
            final int indexInType = seen.getOrDefault(name, 0);
            seen.put(name, indexInType + 1);
            Button item = new Button("▰  " + name + "  ·  " + size);
            item.getStyleClass().add("fleet-ship");
            item.setUserData(new ShipEntry(name, size, indexInType));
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
        refreshFleetSelectionStyles();
        statusLabel.setText("Seleccionado: " + name + " (" + size + " casillas). Haz clic o arrástralo a tu tablero.");
    }

    private void selectFirstAvailableShip() {
        int[] sizes = FleetBuilder.standardSizes();
        String[] names = FleetBuilder.standardNames();
        for (int i = 0; i < names.length; i++) {
            if (remainingShipCount(names[i]) > 0) {
                selectedName = names[i];
                selectedSize = sizes[i];
                return;
            }
        }
    }

    private void startGame() {
        try {
            controller.updateNickname(nickname.getText());
            controller.startGame();
            verifyComputer = false;
            revealButton.setText("Ver rival");
            render();
        } catch (RuntimeException exception) {
            showMessage(exception.getMessage());
        }
    }

    private void toggleVerification() {
        verifyComputer = !verifyComputer;
        revealButton.setText(verifyComputer ? "Ocultar rival" : "Ver rival");
        renderBoards();
    }

    private void confirmNewGame() {
        GameState state = controller.state();
        boolean finished = state.getPhase() == GameState.Phase.WON || state.getPhase() == GameState.Phase.LOST;
        boolean untouched = state.getPhase() == GameState.Phase.PLACING && controller.placedShips() == 0;
        if (finished || untouched) {
            startFreshGame();
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "La partida actual se reemplazará. ¿Iniciar una nueva?", ButtonType.YES, ButtonType.NO);
        confirm.initOwner(stage);
        confirm.setHeaderText("Nueva partida");
        if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            startFreshGame();
        }
    }

    private void startFreshGame() {
        stopActiveTimersAndAnimations();
        verifyComputer = false;
        endOverlayDismissed = false;
        revealButton.setText("Ver rival");
        controller.newGame(activeNickname());
        selectFirstAvailableShip();
        render();
    }

    private void stopActiveTimersAndAnimations() {
        if (computerShotPause != null) {
            computerShotPause.stop();
            computerShotPause = null;
        }
        if (endOverlayAnimation != null) {
            endOverlayAnimation.stop();
            endOverlayAnimation = null;
        }
        if (emblemPulse != null) {
            emblemPulse.stop();
            emblemPulse = null;
        }
    }

    private void render() {
        renderBoards();
        GameState state = controller.state();
        int placed = controller.placedShips();
        boolean placing = state.getPhase() == GameState.Phase.PLACING;
        updateScoreboard(state);
        updatePhaseBadge(state);
        fleetInfo.setText(placed + " / 10 ubicados");

        for (Node item : shipList.getChildren()) {
            if (item instanceof Button button && button.getUserData() instanceof ShipEntry entry) {
                int placedOfType = placedShipCount(entry.name());
                boolean alreadyPlaced = entry.indexInType() < placedOfType;
                button.setDisable(!placing || alreadyPlaced);
                button.setText((alreadyPlaced ? "✓  " : "▰  ") + entry.name() + "  ·  " + entry.size());
            }
        }
        refreshFleetSelectionStyles();

        startButton.setDisable(!placing || placed != 10);
        revealButton.setDisable(!placing);
        shipList.setDisable(!placing);
        horizontal.setDisable(!placing);
        vertical.setDisable(!placing);

        if (state.getPhase() == GameState.Phase.PLACING) {
            statusLabel.setText(placed == 10
                    ? "Flota completa (10/10). Pulsa «INICIAR PARTIDA» para comenzar el combate."
                    : "Elige un barco, oriéntalo y haz clic o arrástralo a Tu Territorio.");
        } else if (state.getPhase() == GameState.Phase.WON) {
            statusLabel.setText("¡Victoria! Hundiste toda la flota rival. Puedes iniciar una nueva partida.");
        } else if (state.getPhase() == GameState.Phase.LOST) {
            statusLabel.setText("Derrota: la máquina hundió tu flota. Pulsa «Nueva partida» para volver a jugar.");
        } else {
            statusLabel.setText(state.getTurn() == GameState.Turn.HUMAN
                    ? "Tu turno: dispara en una casilla del Territorio Rival."
                    : "Turno de la máquina: esperando su disparo...");
        }
        updateEndGameState(state);
    }

    private void refreshFleetSelectionStyles() {
        boolean placing = controller != null && controller.state().getPhase() == GameState.Phase.PLACING;
        boolean markedSelected = false;
        for (Node item : shipList.getChildren()) {
            if (item instanceof Button button && button.getUserData() instanceof ShipEntry entry) {
                button.getStyleClass().remove("fleet-ship-selected");
                if (placing && !button.isDisabled() && !markedSelected && entry.name().equals(selectedName)) {
                    button.getStyleClass().add("fleet-ship-selected");
                    markedSelected = true;
                }
            }
        }
    }

    private void updateScoreboard(GameState state) {
        int playerSunk = state.getComputerBoard().sunkCount();
        int computerSunk = state.getHumanBoard().sunkCount();
        String name = state.getNickname() == null || state.getNickname().isBlank()
                ? "ALMIRANTE" : state.getNickname().strip().toUpperCase();
        playerScoreTitle.setText(name + " (TÚ)");
        playerSunkValue.setText(playerSunk + " / 10");
        computerSunkValue.setText(computerSunk + " / 10");
        shotsSummary.setText("Disparos: Tú " + state.getHumanShots() + " · Máquina " + state.getComputerShots());

        playerScoreBox.getStyleClass().removeAll("score-leading-player", "score-leading-computer");
        computerScoreBox.getStyleClass().removeAll("score-leading-player", "score-leading-computer");
        leaderBadge.getStyleClass().removeAll("leader-win", "leader-loss", "leader-tie", "leader-prep");

        if (state.getPhase() == GameState.Phase.PLACING) {
            leaderBadge.setText("FLOTA UBICADA: " + controller.placedShips() + " / 10");
            leaderBadge.getStyleClass().add("leader-prep");
        } else if (state.getPhase() == GameState.Phase.WON) {
            leaderBadge.setText("¡GANASTE! (" + playerSunk + " - " + computerSunk + ")");
            leaderBadge.getStyleClass().add("leader-win");
            playerScoreBox.getStyleClass().add("score-leading-player");
        } else if (state.getPhase() == GameState.Phase.LOST) {
            leaderBadge.setText("DERROTA (" + playerSunk + " - " + computerSunk + ")");
            leaderBadge.getStyleClass().add("leader-loss");
            computerScoreBox.getStyleClass().add("score-leading-computer");
        } else if (playerSunk > computerSunk) {
            leaderBadge.setText("VAS GANANDO (+" + (playerSunk - computerSunk) + ")");
            leaderBadge.getStyleClass().add("leader-win");
            playerScoreBox.getStyleClass().add("score-leading-player");
        } else if (computerSunk > playerSunk) {
            leaderBadge.setText("MÁQUINA ARRIBA (+" + (computerSunk - playerSunk) + ")");
            leaderBadge.getStyleClass().add("leader-loss");
            computerScoreBox.getStyleClass().add("score-leading-computer");
        } else {
            leaderBadge.setText("EMPATE (" + playerSunk + " - " + computerSunk + ")");
            leaderBadge.getStyleClass().add("leader-tie");
        }
    }

    private void updatePhaseBadge(GameState state) {
        phaseLabel.getStyleClass().removeAll("phase-win", "phase-loss");
        phaseLabel.setText(switch (state.getPhase()) {
            case PLACING -> "PREPARACIÓN";
            case PLAYING -> state.getTurn() == GameState.Turn.HUMAN ? "TU TURNO" : "TURNO DE LA MÁQUINA";
            case WON -> "¡VICTORIA!";
            case LOST -> "DERROTA";
        });
        if (state.getPhase() == GameState.Phase.WON) phaseLabel.getStyleClass().add("phase-win");
        else if (state.getPhase() == GameState.Phase.LOST) phaseLabel.getStyleClass().add("phase-loss");
    }

    private void updateEndGameState(GameState state) {
        GameState.Phase phase = state.getPhase();
        boolean gameOver = phase == GameState.Phase.WON || phase == GameState.Phase.LOST;
        boolean justEnded = gameOver && lastRenderedPhase != phase;
        lastRenderedPhase = phase;

        if (!gameOver) {
            if (endOverlayAnimation != null) endOverlayAnimation.stop();
            if (emblemPulse != null) emblemPulse.stop();
            endOverlayDismissed = false;
            boardsBox.getStyleClass().remove("boards-finished");
            boardsBox.setOpacity(1.0);
            endGameOverlay.setVisible(false);
            endGameOverlay.setManaged(false);
            return;
        }

        boolean won = phase == GameState.Phase.WON;
        if (!boardsBox.getStyleClass().contains("boards-finished")) {
            boardsBox.getStyleClass().add("boards-finished");
        }
        populateEndGameCard(state, won);

        if (endOverlayDismissed) {
            endGameOverlay.setVisible(false);
            endGameOverlay.setManaged(false);
            boardsBox.setOpacity(0.55);
            return;
        }

        endGameOverlay.setVisible(true);
        endGameOverlay.setManaged(true);
        if (justEnded) {
            playEndGameAnimation();
        } else {
            boardsBox.setOpacity(0.30);
            endGameOverlay.setOpacity(1.0);
            endGameCard.setScaleX(1.0);
            endGameCard.setScaleY(1.0);
            endGameCard.setTranslateY(0);
        }
    }

    private void populateEndGameCard(GameState state, boolean won) {
        endGameCard.getStyleClass().removeAll("end-card-win", "end-card-loss");
        endGameIconBox.getStyleClass().removeAll("end-icon-win", "end-icon-loss");
        endGameTitle.getStyleClass().removeAll("end-title-win", "end-title-loss");

        endGameCard.getStyleClass().add(won ? "end-card-win" : "end-card-loss");
        endGameIconBox.getStyleClass().add(won ? "end-icon-win" : "end-icon-loss");
        endGameTitle.getStyleClass().add(won ? "end-title-win" : "end-title-loss");

        endGameIconBox.getChildren().setAll(buildEndEmblem(won));
        String captain = state.getNickname() == null || state.getNickname().isBlank() ? "Almirante" : state.getNickname().strip();
        endGameTitle.setText(won ? "¡VICTORIA!" : "DERROTA");
        endGameSubtitle.setText(won
                ? "¡Excelente comando, " + captain + "! Hundiste los 10 barcos de la flota rival."
                : "La máquina hundió toda tu flota. Reorganiza tus barcos e inténtalo de nuevo.");
        endGameStats.setText("Hundidos · Tú: " + state.getComputerBoard().sunkCount() + "/10   |   Máquina: "
                + state.getHumanBoard().sunkCount() + "/10   |   Disparos: " + state.getHumanShots());
    }

    private Node buildEndEmblem(boolean won) {
        if (won) {
            Polygon star = new Polygon(
                    0, -16, 4.5, -5, 16, -5, 6.8, 2.2, 10, 14,
                    0, 7, -10, 14, -6.8, 2.2, -16, -5, -4.5, -5);
            star.setFill(Color.web("#f5c451"));
            return star;
        }
        Line a = new Line(-11, -11, 11, 11);
        Line b = new Line(-11, 11, 11, -11);
        a.setStroke(Color.web("#ff7676"));
        b.setStroke(Color.web("#ff7676"));
        a.setStrokeWidth(4.0);
        b.setStrokeWidth(4.0);
        return new Group(a, b);
    }

    private void playEndGameAnimation() {
        if (endOverlayAnimation != null) endOverlayAnimation.stop();
        if (emblemPulse != null) emblemPulse.stop();

        endGameOverlay.setOpacity(0);
        endGameCard.setScaleX(0.80);
        endGameCard.setScaleY(0.80);
        endGameCard.setTranslateY(18);
        endGameIconBox.setScaleX(1.0);
        endGameIconBox.setScaleY(1.0);

        FadeTransition dimBoards = new FadeTransition(Duration.millis(420), boardsBox);
        dimBoards.setFromValue(boardsBox.getOpacity());
        dimBoards.setToValue(0.30);

        FadeTransition fadeOverlay = new FadeTransition(Duration.millis(380), endGameOverlay);
        fadeOverlay.setFromValue(0);
        fadeOverlay.setToValue(1.0);

        ScaleTransition popCard = new ScaleTransition(Duration.millis(420), endGameCard);
        popCard.setFromX(0.80);
        popCard.setFromY(0.80);
        popCard.setToX(1.0);
        popCard.setToY(1.0);
        popCard.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition liftCard = new TranslateTransition(Duration.millis(420), endGameCard);
        liftCard.setFromY(18);
        liftCard.setToY(0);
        liftCard.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition entrance = new ParallelTransition(dimBoards, fadeOverlay, popCard, liftCard);
        entrance.setOnFinished(event -> {
            ScaleTransition pulse = new ScaleTransition(Duration.millis(720), endGameIconBox);
            pulse.setFromX(1.0);
            pulse.setFromY(1.0);
            pulse.setToX(1.12);
            pulse.setToY(1.12);
            pulse.setAutoReverse(true);
            pulse.setCycleCount(Animation.INDEFINITE);
            emblemPulse = pulse;
            pulse.play();
        });
        endOverlayAnimation = entrance;
        entrance.play();
    }

    private void dismissEndOverlayToInspect() {
        endOverlayDismissed = true;
        if (emblemPulse != null) {
            emblemPulse.stop();
            emblemPulse = null;
        }
        FadeTransition fadeOut = new FadeTransition(Duration.millis(220), endGameOverlay);
        fadeOut.setFromValue(endGameOverlay.getOpacity());
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(event -> {
            endGameOverlay.setVisible(false);
            endGameOverlay.setManaged(false);
        });
        FadeTransition brightenSlightly = new FadeTransition(Duration.millis(240), boardsBox);
        brightenSlightly.setFromValue(boardsBox.getOpacity());
        brightenSlightly.setToValue(0.55);
        new ParallelTransition(fadeOut, brightenSlightly).play();
        showMessage("Partida finalizada (tablero en modo lectura). Pulsa «Nueva partida» para jugar otra vez.");
    }

    private int placedShipCount(String name) {
        return (int) controller.state().getHumanBoard().getShips().stream()
                .filter(ship -> ship.getName().equals(name)).count();
    }

    private int remainingShipCount(String name) {
        int total = fleetCounts.getOrDefault(name, 0);
        return Math.max(0, total - placedShipCount(name));
    }

    private void renderBoards() {
        fillGrid(humanGrid, true);
        fillGrid(computerGrid, false);
    }

    private void fillGrid(GridPane grid, boolean human) {
        grid.getChildren().clear();
        GameState gameState = controller.state();
        boolean gameOver = gameState.getPhase() == GameState.Phase.WON || gameState.getPhase() == GameState.Phase.LOST;
        Board board = human ? gameState.getHumanBoard() : gameState.getComputerBoard();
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
                boolean hideShip = !human && !verifyComputer && !gameOver && state == CellState.SHIP;
                cell.getStyleClass().add(hideShip ? "cell-empty" : "cell-" + state.name().toLowerCase());
                if (!hideShip) cell.setGraphic(cellGraphic(board, row, col, state));
                cell.setOnAction(event -> cellClicked(human, r, c));
                cell.setMouseTransparent(gameOver);
                if (human && gameState.getPhase() == GameState.Phase.PLACING) {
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
            Line slash = new Line(-4.5, -4.5, 4.5, 4.5);
            Line backslash = new Line(-4.5, 4.5, 4.5, -4.5);
            slash.setStroke(Color.web("#ffbd58"));
            backslash.setStroke(Color.web("#ffbd58"));
            slash.setStrokeWidth(2.2);
            backslash.setStrokeWidth(2.2);
            return new Group(slash, backslash);
        }
        if (state == CellState.HIT) {
            Polygon impact = new Polygon(0, -6.5, 2, -2, 6.5, 0, 2, 2, 0, 6.5, -2, 2, -6.5, 0, -2, -2);
            impact.setFill(Color.WHITE);
            return impact;
        }
        if (state == CellState.SUNK) {
            Polygon explosion = new Polygon(0, -9, 2.7, -3.6, 8, -5.4, 4.5, 0, 9, 3.6, 2.7, 3.6, 0.9, 9, -1.8, 3.6, -8, 5.4, -4.5, 0, -9, -3.6, -2.7, -3.6);
            explosion.setFill(Color.WHITE);
            return explosion;
        }
        return null;
    }

    private Node shipGlyph(Ship ship) {
        Shape hull;
        if (ship.size() == 4) {
            hull = new Rectangle(14, 7, Color.WHITE);
        } else if (ship.size() == 3) {
            Ellipse submarine = new Ellipse(6.5, 3.5);
            submarine.setFill(Color.WHITE);
            hull = submarine;
        } else if (ship.size() == 2) {
            hull = new Polygon(-7, -3, 4.5, -3, 7, 0, 4.5, 3, -7, 3);
            hull.setFill(Color.WHITE);
        } else {
            hull = new Circle(3.8, Color.WHITE);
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
                else if (controller.state().getPhase() == GameState.Phase.WON) showMessage("¡Victoria! Hundiste toda la flota rival.");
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
            if (remainingShipCount(selectedName) == 0) {
                selectFirstAvailableShip();
            }
            render();
            return true;
        } catch (Exception exception) {
            showMessage(exception.getMessage());
            return false;
        }
    }

    private void scheduleComputerShot() {
        if (computerShotPause != null) computerShotPause.stop();
        PauseTransition pause = new PauseTransition(Duration.millis(550));
        pause.setOnFinished(event -> {
            if (controller.state().getPhase() != GameState.Phase.PLAYING
                    || controller.state().getTurn() != GameState.Turn.COMPUTER) return;
            ShotResult result = controller.computerShot();
            render();
            if (controller.state().getPhase() == GameState.Phase.LOST) showMessage("Derrota: la máquina hundió tu flota.");
            else if (result == ShotResult.WATER) showMessage("La máquina falló. Tu turno.");
            else showMessage(result == ShotResult.SUNK ? "La máquina hundió un barco." : "La máquina te tocó.");
            if (controller.state().getPhase() == GameState.Phase.PLAYING
                    && controller.state().getTurn() == GameState.Turn.COMPUTER) scheduleComputerShot();
        });
        computerShotPause = pause;
        pause.play();
    }

    private void showMessage(String message) {
        statusLabel.setText(message == null ? "Ocurrió un error inesperado." : message);
    }
}
