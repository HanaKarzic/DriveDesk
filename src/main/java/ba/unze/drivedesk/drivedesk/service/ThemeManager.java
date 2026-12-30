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

/** Global light/dark theme state shared by both application panels and all dialogs. */
public final class ThemeManager {
    private static final Set<Scene> SCENES = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<Window> OBSERVED_WINDOWS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final List<Consumer<Boolean>> LISTENERS = new ArrayList<>();
    private static boolean darkMode = UserSettings.isDarkMode();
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
        SCENES.add(scene);
        observeWindows();
        addStylesheetLast(scene, "/ba/unze/drivedesk/drivedesk/css/app-ui.css");
        addStylesheetLast(scene, "/ba/unze/drivedesk/drivedesk/css/dark-mode.css");
        applyMode(scene.getRoot(), darkMode);
    }

    public static synchronized void setDarkMode(boolean enabled) {
        darkMode = enabled;
        UserSettings.setDarkMode(enabled);
        SCENES.removeIf(scene -> scene == null || scene.getRoot() == null);
        for (Scene scene : SCENES) {
            if (scene != null && scene.getRoot() != null) {
                addStylesheetLast(scene, "/ba/unze/drivedesk/drivedesk/css/dark-mode.css");
                applyMode(scene.getRoot(), enabled);
            }
        }
        for (Consumer<Boolean> listener : new ArrayList<>(LISTENERS)) {
            try {
                listener.accept(enabled);
            } catch (RuntimeException ignored) { }
        }
    }

    private static void addStylesheetLast(Scene scene, String resourcePath) {
        var resource = ThemeManager.class.getResource(resourcePath);
        if (resource == null) return;
        String url = resource.toExternalForm();
        scene.getStylesheets().remove(url);
        scene.getStylesheets().add(url);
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
