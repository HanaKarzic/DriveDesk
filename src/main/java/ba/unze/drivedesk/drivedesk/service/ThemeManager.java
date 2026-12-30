package ba.unze.drivedesk.drivedesk.service;

import javafx.collections.ListChangeListener;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

/** Global light/dark theme state shared by both application panels and all dialogs. */
public final class ThemeManager {
    private static final Set<Scene> SCENES = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<Window> OBSERVED_WINDOWS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final List<Consumer<Boolean>> LISTENERS = new ArrayList<>();
    private static final Preferences PREFS = Preferences.userNodeForPackage(ThemeManager.class);
    private static final String DARK_CSS = ThemeManager.class.getResource("/ba/unze/drivedesk/drivedesk/css/dark-mode.css").toExternalForm();
    private static boolean darkMode = PREFS.getBoolean("dark-mode", false);
    private static boolean windowsObserved;

    private ThemeManager() { }

    public static synchronized boolean isDarkMode() {
        return darkMode;
    }

    public static synchronized void toggleDarkMode() {
        setDarkMode(!darkMode);
    }

    public static synchronized void addListener(Consumer<Boolean> listener) {
        if (listener != null && !LISTENERS.contains(listener)) {
            LISTENERS.add(listener);
        }
    }

    public static synchronized void removeListener(Consumer<Boolean> listener) {
        LISTENERS.remove(listener);
    }

    public static synchronized void install(Scene scene) {
        if (scene == null || scene.getRoot() == null) return;
        if (SCENES.add(scene)) {
            scene.rootProperty().addListener((obs, oldRoot, newRoot) -> {
                if (oldRoot != null) { applyMode(oldRoot, false); applyToStyledParents(oldRoot, false); }
                if (newRoot != null) applyScene(scene, darkMode);
            });
        }
        observeWindows();
        applyScene(scene, darkMode);
    }

    public static synchronized void setDarkMode(boolean enabled) {
        darkMode = enabled;
        PREFS.putBoolean("dark-mode", enabled);
        SCENES.removeIf(scene -> scene == null || scene.getRoot() == null);
        for (Scene scene : SCENES) {
            if (scene != null && scene.getRoot() != null) {
                applyScene(scene, enabled);
            }
        }
        for (Consumer<Boolean> listener : new ArrayList<>(LISTENERS)) {
            try {
                listener.accept(enabled);
            } catch (RuntimeException ignored) { }
        }
    }

    private static void applyScene(Scene scene, boolean enabled) {
        scene.getStylesheets().remove(DARK_CSS);
        if (enabled) scene.getStylesheets().add(DARK_CSS);
        applyMode(scene.getRoot(), enabled);
        applyToStyledParents(scene.getRoot(), enabled);
    }

    private static void applyToStyledParents(Parent parent, boolean enabled) {
        // Page FXML stylesheets may have higher priority than a Scene stylesheet.
        // Apply the theme after local styles, and remove it entirely in light mode.
        parent.getStylesheets().remove(DARK_CSS);
        if (enabled && !parent.getStylesheets().isEmpty()) parent.getStylesheets().add(DARK_CSS);
        for (var child : parent.getChildrenUnmodifiable()) {
            if (child instanceof Parent nested) applyToStyledParents(nested, enabled);
        }
    }

    private static void applyMode(Parent root, boolean enabled) {
        root.getStyleClass().remove("dark-mode");
        if (enabled) root.getStyleClass().add("dark-mode");
    }

    private static void observeWindows() {
        if (windowsObserved) return;
        windowsObserved = true;
        for (Window window : Window.getWindows()) observeWindow(window);
        Window.getWindows().addListener((ListChangeListener<Window>) change -> {
            while (change.next()) {
                for (Window window : change.getAddedSubList()) observeWindow(window);
            }
        });
    }

    private static void observeWindow(Window window) {
        if (window == null || OBSERVED_WINDOWS.contains(window)) return;
        OBSERVED_WINDOWS.add(window);
        if (window.getScene() != null) install(window.getScene());
        window.sceneProperty().addListener((observable, previous, current) -> install(current));
    }
}
