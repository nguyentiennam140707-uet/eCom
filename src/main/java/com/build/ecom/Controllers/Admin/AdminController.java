package com.build.ecom.Controllers.Admin;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public class AdminController {

    @FXML
    private VBox contentArea;

    private ObservableList<String> users;

    public void initialize() {
        users = FXCollections.observableArrayList(
                "admin1", "user1", "admin2", "user2"
        );
    }

    // Dashboard
    @FXML
    public void showDashboard() {
        contentArea.getChildren().clear();

        Label totalUsers = new Label("Total Users: " + users.size());
        Label totalAdmins = new Label("Total Admins: " +
                users.stream().filter(u -> u.contains("admin")).count());

        contentArea.getChildren().addAll(totalUsers, totalAdmins);
    }

    // Accounts
    @FXML
    public void showAccounts() {
        contentArea.getChildren().clear();

        ListView<String> list = new ListView<>(users);

        Button deleteBtn = new Button("Delete");
        deleteBtn.setOnAction(e -> {
            String selected = list.getSelectionModel().getSelectedItem();
            if (selected != null) {
                users.remove(selected);
            }
        });

        contentArea.getChildren().addAll(list, deleteBtn);
    }

    // Admins
    @FXML
    public void showAdmins() {
        contentArea.getChildren().clear();

        ListView<String> list = new ListView<>();
        list.setItems(users.filtered(u -> u.contains("admin")));

        contentArea.getChildren().add(list);
    }
}