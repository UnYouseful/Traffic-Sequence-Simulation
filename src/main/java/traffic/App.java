package traffic;

import javafx.application.Application;
import javafx.stage.Stage;
import traffic.ui.SimulationView;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        SimulationView view = new SimulationView(stage);
        view.showSettings();
    }

    public static void main(String[] args) {
        launch();
    }

}