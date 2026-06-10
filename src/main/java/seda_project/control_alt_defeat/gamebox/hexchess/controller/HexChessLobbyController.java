package seda_project.control_alt_defeat.gamebox.hexchess.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.TextField;
import java.io.IOException;

public class HexChessLobbyController {

    @FXML
    private TextField player1Name;

    @FXML
    private TextField player2Name;

    @FXML
    public void onStartClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/HexChessBoard.fxml"));
            Parent root = loader.load();
            HexChessController controller = loader.getController();
            controller.initData(player1Name.getText(), player2Name.getText());
            player1Name.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void onBackClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/MainMenu.fxml"));
            Parent root = loader.load();
            player1Name.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
