module seda.project.control.alt.defeat.gamebox {
    requires javafx.controls;
    requires javafx.fxml;
    requires org.slf4j;
    requires ch.qos.logback.classic;

    opens seda_project.control_alt_defeat.gamebox to javafx.fxml;
    exports seda_project.control_alt_defeat.gamebox to javafx.graphics;

    opens seda_project.control_alt_defeat.gamebox.ui to javafx.fxml;
    exports seda_project.control_alt_defeat.gamebox.ui to javafx.graphics;

    opens seda_project.control_alt_defeat.gamebox.tetris.controller to javafx.fxml;
    exports seda_project.control_alt_defeat.gamebox.tetris.controller to javafx.graphics;

    opens seda_project.control_alt_defeat.gamebox.hexchess.controller to javafx.fxml;
    exports seda_project.control_alt_defeat.gamebox.hexchess.controller to javafx.graphics;

    opens seda_project.control_alt_defeat.gamebox.hexchess.network to javafx.fxml;
    exports seda_project.control_alt_defeat.gamebox.hexchess.network;

    opens seda_project.control_alt_defeat.gamebox.hexchess.model to javafx.fxml;
    exports seda_project.control_alt_defeat.gamebox.hexchess.model;
}
