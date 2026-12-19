package battleship.view;

import battleship.ai.FleetBuilder;
import battleship.controller.GameController;
import battleship.model.*;
import battleship.persistence.SaveGameFacade;
import javafx.geometry.*;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.stage.Stage;
import java.util.Optional;
import java.util.function.BiConsumer;

/** Vista JavaFX: presenta ambos tableros y comunica acciones al controlador. */
public final class GameView {
    private final GameController controller;
    private final SaveGameFacade saves;
    private final BorderPane root=new BorderPane();
    private final Label status=new Label();
    private final Label fleetInfo=new Label();
    private final TextField nickname=new TextField("Almirante");
    private final ToggleGroup orientation=new ToggleGroup();
    private final RadioButton horizontal=new RadioButton("Horizontal");
    private final RadioButton vertical=new RadioButton("Vertical");
    private final Button start=new Button("INICIAR PARTIDA");
    private final Button reveal=new Button("Ver flota rival");
    private final Button newGame=new Button("NUEVA PARTIDA");
    private int selectedSize=4;
    private String selectedName="Portaaviones";
    private boolean verifyComputer;
    private final String style="-fx-background-color:#0b1730;-fx-text-fill:#e8f3ff;-fx-font-family:'Segoe UI';";
    public GameView(GameController controller,SaveGameFacade saves) {
        this.controller=controller; this.saves=saves;
        nickname.textProperty().addListener((observable,oldValue,newValue)->controller.updateNickname(newValue));
        root.setStyle(style);
        root.setTop(header());
        root.setCenter(content());
        root.setBottom(statusBar());
        render();
    }
    public Parent root() { return root; }
    public void askResume(Stage owner) {
        GameState saved=saves.load();
        if(saved==null || saved.getPhase()==GameState.Phase.WON || saved.getPhase()==GameState.Phase.LOST) { controller.newGame(nickname.getText()); render(); return; }
        Alert prompt=new Alert(Alert.AlertType.CONFIRMATION,"Se encontró una partida sin terminar. ¿Deseas continuarla?",ButtonType.YES,ButtonType.NO);
        prompt.setTitle("Partida guardada"); prompt.setHeaderText("Continuar o empezar de nuevo");
        Optional<ButtonType> answer=prompt.showAndWait();
        if(answer.isPresent() && answer.get()==ButtonType.YES) {
            try { controller.resume(saved); nickname.setText(saved.getNickname()); }
            catch(RuntimeException e) { controller.newGame(nickname.getText()); }
        } else controller.newGame(nickname.getText());
        render();
        if(controller.state().getPhase()==GameState.Phase.PLAYING && controller.state().getTurn()==GameState.Turn.COMPUTER) scheduleComputerShot();
    }
    private VBox header() {
        Label title=new Label("BATALLA NAVAL"); title.setStyle("-fx-font-size:29px;-fx-font-weight:bold;-fx-text-fill:#f5c451;");
        Label subtitle=new Label("FLOTA DEL CARIBE  /  MISIÓN 04"); subtitle.setStyle("-fx-text-fill:#8da8c6;-fx-letter-spacing:2px;");
        VBox box=new VBox(5,title,subtitle); box.setPadding(new Insets(22,30,15,30)); return box;
    }
    private HBox content() {
        VBox left=setupPanel();
        HBox boards=new HBox(18,boardCard("01  ·  TU TERRITORIO",true),boardCard("02  ·  TERRITORIO RIVAL",false));
        boards.setAlignment(Pos.CENTER); boards.setPadding(new Insets(14,28,22,8));
        HBox row=new HBox(28,left,boards); row.setAlignment(Pos.TOP_CENTER); HBox.setHgrow(boards,Priority.ALWAYS); return row;
    }
    private VBox setupPanel() {
        Label heading=new Label("CENTRO DE MANDO"); heading.setStyle("-fx-text-fill:#f5c451;-fx-font-weight:bold;-fx-font-size:14px;");
        nickname.setPromptText("Nickname"); nickname.setMaxWidth(Double.MAX_VALUE);
        horizontal.setToggleGroup(orientation); vertical.setToggleGroup(orientation); horizontal.setSelected(true);
        HBox axes=new HBox(12,horizontal,vertical);
        VBox ships=new VBox(7);
        int[] sizes=FleetBuilder.standardSizes(); String[] names=FleetBuilder.standardNames();
        for(int i=0;i<sizes.length;i++) {
            final int size=sizes[i]; final String name=names[i];
            Button item=new Button("▰   "+name+"   ·   "+size);
            item.setMaxWidth(Double.MAX_VALUE); item.setStyle("-fx-background-color:#142845;-fx-text-fill:#d8e9fb;-fx-alignment:center-left;");
            item.setOnAction(e->{selectedSize=size; selectedName=name; showStatus("Seleccionado: "+name+" · "+size+" casillas");});
            item.setOnDragDetected(e->{selectedSize=size; selectedName=name; Dragboard db=item.startDragAndDrop(TransferMode.COPY); ClipboardContent cc=new ClipboardContent(); cc.putString(name); db.setContent(cc); e.consume();});
            ships.getChildren().add(item);
        }
        start.setMaxWidth(Double.MAX_VALUE); start.setStyle("-fx-background-color:#f5c451;-fx-text-fill:#102039;-fx-font-weight:bold;");
        start.setOnAction(e->{try{controller.startGame();render();}catch(RuntimeException ex){showStatus(ex.getMessage());}});
        reveal.setMaxWidth(Double.MAX_VALUE); reveal.setOnAction(e->{verifyComputer=!verifyComputer; reveal.setText(verifyComputer?"Ocultar flota rival":"Ver flota rival"); render();});
        newGame.setMaxWidth(Double.MAX_VALUE); newGame.setOnAction(e->{
            Alert confirm=new Alert(Alert.AlertType.CONFIRMATION,"La partida actual se reemplazará. ¿Iniciar una nueva?",ButtonType.YES,ButtonType.NO);
            confirm.setHeaderText("Nueva partida");
            if(confirm.showAndWait().orElse(ButtonType.NO)==ButtonType.YES){verifyComputer=false;controller.newGame(nickname.getText());render();}
        });
        Label note=new Label("Elige un barco y orientación. Haz clic o arrástralo a tu tablero."); note.setWrapText(true); note.setStyle("-fx-text-fill:#8da8c6;");
        VBox box=new VBox(12,heading,new Label("CAPITÁN"),nickname,new Label("ORIENTACIÓN"),axes,new Label("FLOTA"),ships,fleetInfo,reveal,start,newGame,note);
        box.setPadding(new Insets(18)); box.setPrefWidth(245); box.setStyle("-fx-background-color:#101f39;-fx-background-radius:14;"); return box;
    }
    private VBox boardCard(String title,boolean human) {
        Label label=new Label(title); label.setStyle("-fx-text-fill:#b8cee5;-fx-font-weight:bold;");
        GridPane grid=makeGrid(human);
        VBox card=new VBox(10,label,grid); card.setAlignment(Pos.CENTER); card.setPadding(new Insets(15,18,18,18));
        card.setStyle("-fx-background-color:#101f39;-fx-background-radius:14;");
        return card;
    }
    private GridPane makeGrid(boolean human) {
        GridPane grid=new GridPane(); grid.setHgap(3); grid.setVgap(3); grid.setAlignment(Pos.CENTER);
        for(int c=0;c<Board.SIZE;c++) { Label top=new Label(String.valueOf((char)('A'+c))); top.setPrefWidth(31); top.setAlignment(Pos.CENTER); top.setStyle("-fx-text-fill:#8da8c6;"); grid.add(top,c+1,0); }
        for(int r=0;r<Board.SIZE;r++) {
            Label side=new Label(String.format("%02d",r+1)); side.setPrefHeight(31); side.setPrefWidth(27); side.setAlignment(Pos.CENTER); side.setStyle("-fx-text-fill:#8da8c6;"); grid.add(side,0,r+1);
            for(int c=0;c<Board.SIZE;c++) {
                final int row=r,col=c; Button cell=new Button();
                cell.setMinSize(31,31); cell.setMaxSize(31,31); cell.setPadding(Insets.EMPTY);
                cell.setStyle(cellStyle(human,row,col));
                cell.setGraphic(cellGraphic(human,row,col));
                cell.setOnAction(e->onCell(human,row,col));
                if(human) {
                    cell.setOnDragOver(e->{if(e.getGestureSource()!=cell && e.getDragboard().hasString())e.acceptTransferModes(TransferMode.COPY);e.consume();});
                    cell.setOnDragDropped(e->{boolean ok=false;try{controller.placeHumanShip(selectedName,selectedSize,row,col,horizontal.isSelected());ok=true;render();}catch(Exception ex){showStatus(ex.getMessage());}e.setDropCompleted(ok);e.consume();});
                }
                grid.add(cell,c+1,r+1);
            }
        }
        return grid;
    }
    private void onCell(boolean human,int row,int col) {
        try {
            if(controller.state().getPhase()==GameState.Phase.PLACING && human) {
                controller.placeHumanShip(selectedName,selectedSize,row,col,horizontal.isSelected());
                render();
            } else if(!human && controller.state().getPhase()==GameState.Phase.PLAYING) {
                ShotResult result=controller.humanShot(row,col);
                render();
                if(result==ShotResult.ALREADY_SHOT) showStatus("Ya disparaste a esa coordenada.");
                else if(controller.state().getPhase()==GameState.Phase.WON) showStatus("¡Victoria! Hundiste toda la flota rival.");
                else if(result==ShotResult.WATER) {
                    showStatus("Agua. La máquina está respondiendo...");
                    scheduleComputerShot();
                } else showStatus(result==ShotResult.SUNK?"¡Hundido! Puedes disparar otra vez.":"¡Tocado! Puedes disparar otra vez.");
            }
        } catch(Exception ex) { showStatus(ex.getMessage()); }
    }
    private void scheduleComputerShot() {
        PauseTransition pause=new PauseTransition(Duration.millis(550));
        pause.setOnFinished(event->{
            if(controller.state().getPhase()!=GameState.Phase.PLAYING || controller.state().getTurn()!=GameState.Turn.COMPUTER) return;
            ShotResult result=controller.computerShot();
            render();
            if(controller.state().getPhase()==GameState.Phase.LOST) showStatus("La máquina hundió tu flota. Fin de la partida.");
            else if(result==ShotResult.WATER) showStatus("La máquina falló. Tu turno.");
            else showStatus(result==ShotResult.SUNK?"La máquina hundió un barco. Vuelve a disparar.":"La máquina te tocó. Vuelve a disparar.");
            if(controller.state().getPhase()==GameState.Phase.PLAYING && controller.state().getTurn()==GameState.Turn.COMPUTER) scheduleComputerShot();
        });
        pause.play();
    }
    private Node cellGraphic(boolean human,int r,int c) {
        Board board=human?controller.state().getHumanBoard():controller.state().getComputerBoard();
        CellState state=board.getCell(r,c);
        if(!human && !verifyComputer && state==CellState.SHIP) state=CellState.EMPTY;
        return switch(state) {
            case EMPTY -> null;
            case SHIP -> { Polygon diamond=new Polygon(0,4,4,0,8,4,4,8); diamond.setFill(Color.WHITE); yield diamond; }
            case MISS -> { Circle dot=new Circle(3); dot.setFill(Color.web("#91a9c1")); yield dot; }
            case HIT -> { Polygon star=new Polygon(4,0,5,3,8,4,5,5,4,8,3,5,0,4,3,3); star.setFill(Color.WHITE); yield star; }
            case SUNK -> { Rectangle block=new Rectangle(9,9); block.setArcWidth(2); block.setArcHeight(2); block.setFill(Color.WHITE); yield block; }
        };
    }
    private String cellStyle(boolean human,int r,int c) {
        String color="#173453";
        Board b=human?controller.state().getHumanBoard():controller.state().getComputerBoard();
        CellState s=b.getCell(r,c);
        if(!human&&!verifyComputer&&s==CellState.SHIP)s=CellState.EMPTY;
        color=switch(s){case EMPTY->"#173453";case SHIP->"#56a8e8";case MISS->"#0b172f";case HIT->"#f5a742";case SUNK->"#e65353";};
        return "-fx-background-color:"+color+";-fx-text-fill:#ffffff;-fx-background-radius:5;-fx-font-weight:bold;";
    }
    private HBox statusBar() {
        status.setStyle("-fx-text-fill:#c2d5e8;-fx-background-color:#101f39;-fx-background-radius:8;");
        HBox box=new HBox(status); box.setPadding(new Insets(10,25,18,25)); return box;
    }
    private void showStatus(String text) { status.setText("  "+text); }
    private void render() {
        root.setCenter(content());
        GameState s=controller.state();
        fleetInfo.setText("Barcos ubicados: "+controller.placedShips()+" / 10     |     Hundidos: "+s.getComputerBoard().sunkCount()+"");
        reveal.setDisable(s.getPhase()!=GameState.Phase.PLACING);
        start.setDisable(s.getPhase()!=GameState.Phase.PLACING);
        if(s.getPhase()==GameState.Phase.PLACING) showStatus("FASE DE PREPARACIÓN · Coloca la flota completa.");
        else if(s.getPhase()==GameState.Phase.WON) showStatus("VICTORIA · Hundiste toda la flota rival.");
        else if(s.getPhase()==GameState.Phase.LOST) showStatus("DERROTA · La máquina hundió tu flota.");
        else showStatus("EN COMBATE · Disparos: "+s.getHumanShots()+" · Rival: "+s.getComputerShots());
    }
}