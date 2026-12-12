package com.lanezero.car.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Verifies FXML <-> controller wiring without needing a JavaFX toolkit/display: every fx:id has an
 * @FXML field, every onAction handler exists, and the controller class named in the FXML is the right one.
 */
class ScreenContractTest {

    private record Fxml(String controller, Set<String> ids, Set<String> handlers) { }

    private static Fxml parse(String resource) throws Exception {
        try (InputStream in = ScreenContractTest.class.getResourceAsStream(resource)) {
            assertNotNull(in, resource + " missing");
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            Document doc = f.newDocumentBuilder().parse(in);
            Set<String> ids = new HashSet<>();
            Set<String> handlers = new HashSet<>();
            walk(doc.getDocumentElement(), ids, handlers);
            return new Fxml(doc.getDocumentElement().getAttributeNS("http://javafx.com/fxml", "controller"), ids, handlers);
        }
    }

    private static void walk(Element e, Set<String> ids, Set<String> handlers) {
        String id = e.getAttributeNS("http://javafx.com/fxml", "id");
        if (!id.isEmpty()) ids.add(id);
        String action = e.getAttribute("onAction");
        if (action.startsWith("#")) handlers.add(action.substring(1));
        NodeList kids = e.getChildNodes();
        for (int i = 0; i < kids.getLength(); i++) {
            Node n = kids.item(i);
            if (n instanceof Element child) walk(child, ids, handlers);
        }
    }

    private static void check(String resource, Class<?> controller) throws Exception {
        Fxml fxml = parse(resource);
        assertEquals(controller.getName(), fxml.controller());
        Set<String> fields = new HashSet<>();
        for (Field f : controller.getDeclaredFields()) {
            if (f.isAnnotationPresent(javafx.fxml.FXML.class)) fields.add(f.getName());
        }
        Set<String> methods = new HashSet<>();
        for (Method m : controller.getDeclaredMethods()) {
            if (m.isAnnotationPresent(javafx.fxml.FXML.class)) methods.add(m.getName());
        }
        for (String id : fxml.ids()) assertTrue(fields.contains(id), resource + ": no @FXML field for fx:id=" + id);
        for (String h : fxml.handlers()) assertTrue(methods.contains(h), resource + ": no @FXML method " + h);
        List<String> unused = new ArrayList<>(fields);
        unused.removeAll(fxml.ids());
        assertTrue(unused.isEmpty(), resource + ": @FXML fields missing from the FXML: " + unused);
        assertNotNull(controller.getConstructor(), "controller needs a public no-arg constructor");
    }

    @Test
    void mainMenuFxmlMatchesController() throws Exception {
        check(ScreenIds.MAIN_MENU_FXML, MainMenuController.class);
    }

    @Test
    void garageFxmlMatchesController() throws Exception {
        check(ScreenIds.GARAGE_FXML, GarageController.class);
    }

    @Test
    void settingsFxmlMatchesController() throws Exception {
        check(ScreenIds.SETTINGS_FXML, SettingsController.class);
    }

    @Test
    void mainMenuButtonsNavigateToTheRightScreens() {
        List<String> visited = new ArrayList<>();
        MainMenuController c = new MainMenuController();
        c.configure(visited::add, "ana");
        c.onPlay();
        c.onGarage();
        c.onLeaderboard();
        c.onSettings();
        c.onDashboard();
        assertEquals(List.of(ScreenIds.TRACK_SELECT, ScreenIds.GARAGE, ScreenIds.LEADERBOARD,
                ScreenIds.SETTINGS, ScreenIds.DASHBOARD), visited);
    }

    @Test
    void mainMenuWithoutConfigureDoesNotCrash() {
        assertDoesNotThrow(() -> new MainMenuController().onPlay());
    }

    @Test
    void configureRejectsNullNavigation() {
        assertThrows(NullPointerException.class, () -> new MainMenuController().configure(null, "x"));
    }

    @Test
    void screenIdsAreDistinct() {
        Set<String> ids = Set.of(ScreenIds.MAIN_MENU, ScreenIds.GARAGE, ScreenIds.SETTINGS,
                ScreenIds.TRACK_SELECT, ScreenIds.LEADERBOARD, ScreenIds.DASHBOARD);
        assertEquals(6, ids.size());
    }

    @Test
    void person2StylesheetExistsAndIsScoped() throws Exception {
        try (InputStream in = ScreenContractTest.class.getResourceAsStream("/css/person2-screens.css")) {
            assertNotNull(in, "/css/person2-screens.css missing");
            String css = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            String noComments = css.replaceAll("(?s)/\\*.*?\\*/", "");
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("([^{}]+)\\{[^{}]*\\}").matcher(noComments);
            int rules = 0;
            while (m.find()) {
                rules++;
                for (String sel : m.group(1).split(",")) {
                    String s = sel.trim();
                    assertTrue(s.contains(".lz-main-menu") || s.contains(".lz-garage") || s.contains(".lz-settings"),
                            "Unscoped CSS selector: " + s);
                }
            }
            assertTrue(rules > 20);
        }
    }

    @Test
    void fxmlScreensLoadWithFXMLLoader() throws Exception {
        ensureJavaFxToolkit();
        for (String fxml : List.of(ScreenIds.MAIN_MENU_FXML, ScreenIds.GARAGE_FXML, ScreenIds.SETTINGS_FXML)) {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    ScreenContractTest.class.getResource(fxml));
            javafx.scene.Parent root = runOnFxThread(loader::load);
            assertNotNull(root, fxml + " root should not be null");
            assertNotNull(loader.getController(), fxml + " controller should not be null");
        }
    }

    private static void ensureJavaFxToolkit() throws InterruptedException {
        java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
        try {
            javafx.application.Platform.startup(latch::countDown);
            latch.await(10, java.util.concurrent.TimeUnit.SECONDS);
        } catch (IllegalStateException alreadyRunning) {
            // Toolkit already initialized
        }
    }

    private static <T> T runOnFxThread(java.util.concurrent.Callable<T> task) throws Exception {
        if (javafx.application.Platform.isFxApplicationThread()) {
            return task.call();
        }
        java.util.concurrent.CompletableFuture<T> future = new java.util.concurrent.CompletableFuture<>();
        javafx.application.Platform.runLater(() -> {
            try {
                future.complete(task.call());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });
        return future.get(10, java.util.concurrent.TimeUnit.SECONDS);
    }
}
