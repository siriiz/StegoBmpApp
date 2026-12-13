package ru.sut.stego;

import javafx.application.Application;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.stego.ui.MainController;


public class MainApp extends Application {
    private static final Logger logger = LogManager.getLogger(MainApp.class);


    @Override
    public void start(Stage primaryStage) {
        logger.info("Инициализация приложения");
        new MainController().show(primaryStage);
    }


    public static void main(String[] args) {
        launch(args);
    }
}