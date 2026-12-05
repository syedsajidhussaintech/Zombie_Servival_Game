package com.zombiesurvival;

import com.zombiesurvival.engine.GameEngine;
import com.zombiesurvival.engine.InputManager;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * Main JavaFX Application Entry Point.
 */
public class Main extends Application {

    public static final double DEFAULT_WIDTH = 1280;
    public static final double DEFAULT_HEIGHT = 720;

    private GameEngine engine;

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("ZOMBIE OUTBREAK: TACTICAL SURVIVAL [DSA & AI ENGINE]");

        Canvas canvas = new Canvas(DEFAULT_WIDTH, DEFAULT_HEIGHT);
        StackPane root = new StackPane(canvas);
        root.setStyle("-fx-background-color: #090b0e;");

        Scene scene = new Scene(root, DEFAULT_WIDTH, DEFAULT_HEIGHT, Color.web("#090b0e"));

        InputManager inputManager = new InputManager();
        inputManager.attach(scene);

        engine = new GameEngine(canvas, inputManager);

        // Bind canvas resizing to stage dimensions
        scene.widthProperty().addListener((obs, oldVal, newVal) -> engine.handleResize(newVal.doubleValue(), canvas.getHeight()));
        scene.heightProperty().addListener((obs, oldVal, newVal) -> engine.handleResize(canvas.getWidth(), newVal.doubleValue()));

        primaryStage.setScene(scene);
        primaryStage.setMinWidth(960);
        primaryStage.setMinHeight(580);
        primaryStage.setOnCloseRequest(e -> engine.stop());
        primaryStage.show();

        engine.start();
    }

    @Override
    public void stop() {
        if (engine != null) {
            engine.stop();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}

