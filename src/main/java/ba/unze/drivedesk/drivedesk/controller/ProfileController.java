package ba.unze.drivedesk.drivedesk.controller;
import ba.unze.drivedesk.drivedesk.model.UserProfile;
import ba.unze.drivedesk.drivedesk.service.UserProfileService;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.fxml.FXML;
import javafx.beans.binding.Bindings;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

public class ProfileController {
    @FXML private VBox profileBody;
    @FXML private StackPane heroBanner;
    @FXML private ImageView avatarImage;
    @FXML private Label heroName;
    @FXML private Label heroSubtitle;
    @FXML private Label roleLabel;
    @FXML private Label roleBadge;
    @FXML private Label roleDescription;
    @FXML private Label summaryName;
    @FXML private Label summaryUsername;
    @FXML private Label summaryEmail;
    @FXML private Label summaryPhone;
    @FXML private Label summaryRole;
    @FXML private Label summaryDate;
    @FXML private VBox overview;
    @FXML private VBox settingsContent;
    @FXML private VBox quickActionsCard;
    @FXML private HBox statsRow;
    @FXML private Label statCandidates;
    @FXML private Label statToday;
    @FXML private Label statCompleted;
    @FXML private Label statPayments;
    @FXML private CheckBox compactCheck;
    @FXML private CheckBox bosnianCheck;
    @FXML private CheckBox englishCheck;
    @FXML private CheckBox lightCheck;
    @FXML private CheckBox darkCheck;
    @FXML private Label demoDetails;
    @FXML private ImageView settingsAvatar;
    @FXML private StackPane settingsBanner;
    @FXML private Label settingsName;
    @FXML private Label settingsEmail;
    @FXML private Label settingsPhone;

    private Consumer<String> navigation = destination -> {};
    private ProfileEditDialog.Details details = new ProfileEditDialog.Details("", "", "", "");
    private boolean edited;
    private Preferences preferences;
    private File selectedImageFile;
    private boolean useEnglish;
    private final UserProfileService userProfileService = new UserProfileService();

    public void setNavigation(Consumer<String> navigation) {
        this.navigation = navigation;
    }

    public void showBasic() {
        closeDetails();
    }

    private void configureCardHover(Node node) {
        if (node.getStyleClass().contains("profile-card")
                || node.getStyleClass().contains("profile-stat")
                || node.getStyleClass().contains("profile-quick-button")) {
            CardHoverEffects.attach(node);
        }
        if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(this::configureCardHover);
        }
    }

    @FXML private void initialize() {
        configureCardHover(overview);
        Rectangle bannerClip = new Rectangle();
        bannerClip.setArcWidth(30);
        bannerClip.setArcHeight(30);
        bannerClip.widthProperty().bind(heroBanner.widthProperty());
        bannerClip.heightProperty().bind(heroBanner.heightProperty());
        heroBanner.setClip(bannerClip);
        for (Node node : statsRow.getChildren()) {
            if (node instanceof StackPane card && card.getChildren().get(0) instanceof Pane decoration) {
                Rectangle clip = new Rectangle();
                clip.setArcWidth(14);
                clip.setArcHeight(14);
                clip.widthProperty().bind(decoration.widthProperty());
                clip.heightProperty().bind(decoration.heightProperty());
                decoration.setClip(clip);
                if (decoration.getChildren().size() == 2
                        && decoration.getChildren().get(0) instanceof Circle large
                        && decoration.getChildren().get(1) instanceof Circle small) {
                    large.layoutXProperty().bind(decoration.widthProperty().multiply(0.88));
                    small.layoutXProperty().bind(decoration.widthProperty().multiply(0.75));
                    small.layoutYProperty().bind(decoration.heightProperty().multiply(0.94));
                }
            }
        }
        settingsAvatar.imageProperty().bind(avatarImage.imageProperty());
        settingsAvatar.viewportProperty().bind(avatarImage.viewportProperty());
        settingsAvatar.visibleProperty().bind(avatarImage.visibleProperty());
        settingsBanner.styleProperty().bind(heroBanner.styleProperty());
        settingsName.textProperty().bind(summaryName.textProperty());
        settingsEmail.textProperty().bind(summaryEmail.textProperty());
        settingsPhone.textProperty().bind(summaryPhone.textProperty());demoDetails.visibleProperty().bind(Bindings.or(summaryName.textProperty().isEqualTo("—"),
                Bindings.or(summaryEmail.textProperty().isEqualTo("—"), summaryPhone.textProperty().isEqualTo("—"))));
        demoDetails.managedProperty().bind(demoDetails.visibleProperty());
        User user = UserSession.getCurrentUser();
        bosnianCheck.setSelected(true);
        lightCheck.setSelected(true);
        if (user == null) {
            applyProfileDemo();
            configureLanguage();
            return;
        }
        preferences = Preferences.userRoot().node("DriveDesk/profileAppearance/" + user.getUserId());
        compactCheck.setSelected(preferences.getBoolean("compact", false));
        useEnglish = "English".equals(preferences.get("language", "Bosanski"));
        bosnianCheck.setSelected(!useEnglish);
        englishCheck.setSelected(useEnglish);
        boolean dark = preferences.getBoolean("darkTheme", false);
        lightCheck.setSelected(!dark);
        darkCheck.setSelected(dark);
        applyTheme(dark);
        applyDisplay();
        File avatar = storedImage("avatar");
        Image avatarValue = readImage(avatar);
        if (avatarValue != null) applyAvatar(avatarValue);
        File banner = storedImage("banner");
        if (readImage(banner) != null) applyBanner(banner);
        String username = display(user.getUsername());
        summaryUsername.setText(username);
        if (!"—".equals(username)) heroName.setText(username);
        String role = user.getRoleName();
        if (role != null && !role.isBlank()) {
            String label = role.equalsIgnoreCase("ADMIN") ? "Administrator"
                    : role.equalsIgnoreCase("INSTRUCTOR") ? "Instruktor" : role;
            roleLabel.setText(label);
            roleBadge.setText(label);
            summaryRole.setText(label);
            heroSubtitle.setText(label);
        }
        statCandidates.setText("24");
        statToday.setText("6");
        statCompleted.setText("18");
        statPayments.setText("12");

        loadCurrentUserProfile();
        configureLanguage();
    }

    private void applyProfileDemo() {
        statCandidates.setText("24");
        statToday.setText("6");
        statCompleted.setText("18");
        statPayments.setText("12");
        if ("admin".equals(profileBody.getUserData())) {
            details = new ProfileEditDialog.Details("Marko", "Horvat", "marko.horvat@example.com", "061 123 456");
            summaryName.setText("Marko Horvat");
            summaryEmail.setText(details.email());
            summaryPhone.setText(details.phone());
            summaryDate.setText("9. 12. 2026.");
            heroName.setText("Marko Horvat");
            return;
        }
        applyInstructorDemo();
    }

    private void applyInstructorDemo() {
        if (!"instructor".equals(profileBody.getUserData())) return;
        details = new ProfileEditDialog.Details("Amir", "Kovač", "amir.kovac@example.com", "061 234 567");
        summaryName.setText("Amir Kovač");
        summaryUsername.setText("amir.kovac");
        summaryEmail.setText(details.email());
        summaryPhone.setText(details.phone());
        summaryDate.setText("12. 9. 2026.");
        heroName.setText("Amir Kovač");
        heroSubtitle.setText("Instruktor");
        roleLabel.setText("Instruktor");
        roleBadge.setText("Instruktor");
        summaryRole.setText("Instruktor");
    }

    public void restoreEditsFrom(ProfileController previous) {
        if (previous == null || !previous.edited) return;
        details = previous.details;
        edited = true;
        updateDetails();
    }

    private void updateDetails() {
        String name = (details.firstName() + " " + details.lastName()).trim();
        summaryName.setText(display(name));
        if (!name.isBlank()) {
            heroName.getProperties().remove("profile.originalText");
            heroName.setText(name);
        }
        summaryEmail.setText(display(details.email()));
        summaryPhone.setText(display(details.phone()));
    }

    private void configureLanguage() {
        translateProfile();
    }

    private boolean english() {
        return useEnglish;
    }

    @FXML private void changeLanguage(javafx.event.ActionEvent event) {
        useEnglish = event.getSource() == englishCheck;
        bosnianCheck.setSelected(!useEnglish);
        englishCheck.setSelected(useEnglish);
        if (preferences != null) preferences.put("language", useEnglish ? "English" : "Bosanski");
        translateProfile();
    }

    @FXML private void changeTheme(javafx.event.ActionEvent event) {
        boolean dark = event.getSource() == darkCheck;
        lightCheck.setSelected(!dark);
        darkCheck.setSelected(dark);
        applyTheme(dark);
        if (preferences != null) preferences.putBoolean("darkTheme", dark);
    }

    private void applyTheme(boolean dark) {
        profileBody.getStyleClass().remove("profile-dark");
        if (dark) profileBody.getStyleClass().add("profile-dark");
    }

    private void translateProfile() {
        translateNode(profileBody);
    }

    private void translateNode(Node node) {
        if (node instanceof Labeled label && !label.textProperty().isBound()) {
            String key = "profile.originalText";
            String original = (String) label.getProperties().get(key);
            if (original == null && ProfileLanguage.hasTranslation(label.getText())) {
                original = label.getText();
                label.getProperties().put(key, original);
            }
            if (original != null) label.setText(ProfileLanguage.text(original, english()));
        }
        if (node instanceof Control) return;
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) translateNode(child);
        }
    }

    @FXML private void quickAction(javafx.event.ActionEvent event) {
        String destination = ((Button) event.getSource()).getId();
        if ("settings".equals(destination)) showSettings();
        else navigation.accept(destination);
    }

    @FXML
    private void editBasic() {
        ProfileEditDialog.show(
                heroBanner.getScene().getWindow(),
                details,
                english(),
                updated -> {
                    try {
                        userProfileService.updateCurrentUserProfile(
                                updated.firstName(),
                                updated.lastName(),
                                updated.email(),
                                updated.phone()
                        );

                        details = updated;
                        edited = true;
                        updateDetails();

                        return true;

                    } catch (RuntimeException exception) {
                        showProfileError(
                                "Izmjene profila nisu sačuvane.",
                                exception
                        );

                        return false;
                    }
                }
        );
    }

    @FXML public void showSettings() {
        closeDetails();
        setShown(overview, false);
        setShown(settingsContent, true);
    }

    @FXML private void showPassword() {
        ProfilePasswordDialog.show(heroBanner.getScene().getWindow(), english());
    }

    private void closeDetails() {
        setShown(overview, true);
        setShown(settingsContent, false);
    }

    private static void setShown(VBox section, boolean shown) {
        section.setManaged(shown);
        section.setVisible(shown);
    }

    @FXML private void chooseAvatar() {
        Image image = chooseImage("Odaberi profilnu sliku");
        if (image == null) return;
        applyAvatar(image);
        if (preferences != null) preferences.put("avatar", selectedImageFile.getAbsolutePath());
    }

    private void applyAvatar(Image image) {
        double size = Math.min(image.getWidth(), image.getHeight());
        avatarImage.setViewport(new Rectangle2D((image.getWidth() - size) / 2,
                (image.getHeight() - size) / 2, size, size));
        avatarImage.setImage(image);
        avatarImage.setManaged(true);
        avatarImage.setVisible(true);
    }

    @FXML private void chooseBanner() {
        Image image = chooseImage("Odaberi banner");
        if (image == null) return;
        applyBanner(selectedImageFile);
        if (preferences != null) preferences.put("banner", selectedImageFile.getAbsolutePath());
    }

    private void applyBanner(File file) {
        if (file == null) return;

        heroBanner.setStyle(
                "-fx-background-image: url('" + file.toURI().toASCIIString() + "');"
                        + "-fx-background-size: cover;"
        );
    }

    private Image chooseImage(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(ProfileLanguage.text(title, english()));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Slike", "*.png", "*.jpg", "*.jpeg"));
        File file = chooser.showOpenDialog(heroBanner.getScene().getWindow());
        if (file == null) return null;
        Image image = readImage(file);
        if (image != null) {
            selectedImageFile = file;
            return image;
        }
        new Alert(Alert.AlertType.ERROR, ProfileLanguage.text("Sliku nije moguće otvoriti.", english())).showAndWait();
        return null;
    }

    private static Image readImage(File file) {
        if (file == null || !file.isFile()) return null;
        try (InputStream stream = Files.newInputStream(file.toPath())) {
            Image image = new Image(stream);
            if (!image.isError() && image.getWidth() > 0 && image.getHeight() > 0) return image;
        } catch (IOException ignored) {
        }
        return null;
    }

    private File storedImage(String key) {
        String path = preferences == null ? "" : preferences.get(key, "");
        return path.isEmpty() ? null : new File(path);
    }

    @FXML private void resetAvatar() {
        avatarImage.setVisible(false);
        avatarImage.setManaged(false);
        avatarImage.setImage(null);
        if (preferences != null) preferences.remove("avatar");
    }

    @FXML private void resetBanner() {
        heroBanner.setStyle("");
        if (preferences != null) preferences.remove("banner");
    }

    @FXML private void applyLayout() {
        profileBody.getStyleClass().remove("profile-compact");
        if (compactCheck.isSelected()) profileBody.getStyleClass().add("profile-compact");
    }

    @FXML private void applyDisplay() {
        applyLayout();
        if (preferences != null) {
            preferences.putBoolean("compact", compactCheck.isSelected());
        }
    }

    @FXML private void resetDisplay() {
        compactCheck.setSelected(false);
        useEnglish = false;
        bosnianCheck.setSelected(true);
        englishCheck.setSelected(false);
        lightCheck.setSelected(true);
        darkCheck.setSelected(false);
        applyTheme(false);
        if (preferences != null) {
            preferences.put("language", "Bosanski");
            preferences.putBoolean("darkTheme", false);
        }
        translateProfile();
        resetAvatar();
        resetBanner();
        applyDisplay();
    }
    private void loadCurrentUserProfile() {
        User user = UserSession.getCurrentUser();

        if (user == null) return;

        try {
            UserProfile profile = userProfileService.getCurrentUserProfile();

            details = new ProfileEditDialog.Details(
                    profile.getFirstName(),
                    profile.getLastName(),
                    profile.getEmail(),
                    profile.getPhone()
            );

            summaryUsername.setText(display(user.getUsername()));

            updateDetails();



            String fullName = profile.getFullName();

            if (fullName == null || fullName.isBlank()) {
                heroName.setText(display(user.getUsername()));
            }

        }  catch (RuntimeException exception) {
        exception.printStackTrace();

        showProfileError(
                "Podaci profila nisu učitani.",
                exception
        );
    }
    }

    private void showProfileError(String message, Exception exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Greška");
        alert.setHeaderText(message);
        alert.setContentText(
                exception.getMessage() == null
                        ? "Došlo je do neočekivane greške."
                        : exception.getMessage()
        );

        if (heroBanner.getScene() != null
                && heroBanner.getScene().getWindow() != null) {
            alert.initOwner(heroBanner.getScene().getWindow());
        }

        alert.showAndWait();
    }
    private static String display(String value) {
        return value == null || value.isBlank() ? "—" : value.trim();
    }
}
