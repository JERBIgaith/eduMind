package org.example.edumind_ai.ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.example.edumind_ai.AppState;
import org.example.edumind_ai.data.DatabaseManager;
import org.example.edumind_ai.data.User;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class LoginController implements Initializable {

    @FXML private ListView<User> profileList;
    @FXML private ComboBox<String> avatarCombo;
    @FXML private TextField nameField;
    @FXML private Label statusLabel;

    private static final String[] AVATARS = {
        "Etudiant", "Enseignant", "Personnel"
    };

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Populate avatar combo
        avatarCombo.getItems().addAll(AVATARS);
        avatarCombo.setValue("🎓");

        // Custom cell for profile list — show role + name
        profileList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);
                if (empty || user == null) {
                    setText(null);
                } else {
                    setText("[" + user.getAvatar() + "]  " + user.getName());
                    setStyle("-fx-font-size: 14px; -fx-padding: 8 12 8 12;");
                }
            }
        });

        refreshProfiles();
    }

    private void refreshProfiles() {
        List<User> users = DatabaseManager.getAllUsers();
        profileList.getItems().setAll(users);
        if (!users.isEmpty()) {
            profileList.getSelectionModel().selectFirst();
        }
    }

    @FXML private void loginSelected() {
        User selected = profileList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setStatus("⚠️ Sélectionnez un profil.", "status-warn");
            return;
        }
        launchApp(selected);
    }

    @FXML private void createProfile() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            setStatus("⚠️ Entrez un prénom.", "status-warn");
            return;
        }
        String avatar = avatarCombo.getValue();
        if (avatar == null) avatar = "🎓";

        int id = DatabaseManager.createUser(name, avatar);
        if (id > 0) {
            nameField.clear();
            setStatus("✅ Profil créé ! Sélectionnez-le et connectez-vous.", "status-ok");
            refreshProfiles();
            // Auto-select the new profile
            List<User> users = profileList.getItems();
            for (User u : users) {
                if (u.getId() == id) {
                    profileList.getSelectionModel().select(u);
                    break;
                }
            }
        } else {
            setStatus("❌ Erreur lors de la création.", "status-error");
        }
    }

    private void launchApp(User user) {
        AppState.getInstance().setCurrentUser(user);
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main-window.fxml"));
            Scene scene = new Scene(loader.load(), 1200, 750);
            // Apply base CSS
            scene.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());
            // Apply dark mode if user preference
            if ("dark".equals(user.getTheme())) {
                scene.getStylesheets().add(getClass().getResource("/styles/dark.css").toExternalForm());
            }
            Stage stage = (Stage) profileList.getScene().getWindow();
            stage.setScene(scene);
            stage.setTitle("EduMind AI — " + user.getName());
            stage.setMinWidth(900);
            stage.setMinHeight(600);
        } catch (Exception e) {
            setStatus("❌ Erreur : " + e.getMessage(), "status-error");
            e.printStackTrace();
        }
    }

    private void setStatus(String msg, String style) {
        statusLabel.setText(msg);
        statusLabel.getStyleClass().removeAll("status-ok", "status-warn", "status-error", "status-info");
        if (!style.isBlank()) statusLabel.getStyleClass().add(style);
    }
}
