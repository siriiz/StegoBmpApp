package ru.sut.stego.ui;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.stego.exception.SteganographyException;
import ru.sut.stego.model.BmpContainer;
import ru.sut.stego.service.BitPlaneVisualizer;
import ru.sut.stego.service.BmpCodec;
import ru.sut.stego.service.LsbSteganographyService;

import java.io.File;
import java.nio.file.Path;

/**
 * Контроллер главного окна приложения стеганографии BMP.
 */
public class MainController {
    private static final Logger logger = LogManager.getLogger(MainController.class);

    private final BmpCodec bmpCodec = new BmpCodec();
    private final LsbSteganographyService stegoService = new LsbSteganographyService();
    private final BitPlaneVisualizer visualizer = new BitPlaneVisualizer();

    private final TextField originalPathField = new TextField();
    private final TextField stegoPathField = new TextField();
    private final TextArea messageArea = new TextArea();
    private final Label statusLabel = new Label("Выберите исходный BMP-файл для начала работы");

    private final ImageView originalView = createPreviewView();
    private final ImageView originalLsbView = createPreviewView();
    private final ImageView stegoView = createPreviewView();
    private final ImageView stegoLsbView = createPreviewView();

    private BmpContainer originalContainer;
    private BmpContainer stegoContainer;

    /**
     * Инициализирует и отображает главное окно приложения.
     *
     * @param stage главное окно JavaFX
     */
    public void show(Stage stage) {
        stage.setTitle("Стеганография НЗБ (LSB) в BMP — Вариант 26");

        BorderPane root = new BorderPane();
        root.setTop(buildTopPanel(stage));
        root.setCenter(new ScrollPane(buildImagesGrid()));

        stage.setScene(new Scene(root, 920, 740));
        stage.show();
        logger.info("Главное окно приложения запущено");
    }

    /**
     * Создаёт верхнюю панель управления с полями путей, полем текста, кнопками действий и статусом.
     *
     * @param stage главное окно приложения для открытия диалогов выбора/сохранения файлов
     * @return настроенный контейнер верхней панели {@link VBox}
     */
    private VBox buildTopPanel(Stage stage) {
        Button browseOriginalBtn = new Button("Выбрать оригинал...");
        browseOriginalBtn.setOnAction(e -> chooseOriginalFile(stage));

        Button browseStegoBtn = new Button("Выбрать файл с вложением...");
        browseStegoBtn.setOnAction(e -> chooseStegoFile(stage));

        Button embedAndSaveBtn = new Button("Вложить текст и сохранить BMP");
        embedAndSaveBtn.setOnAction(e -> embedAndSave(stage));

        Button extractBtn = new Button("Извлечь текст из вложения");
        extractBtn.setOnAction(e -> extractFromStego());

        originalPathField.setPrefWidth(420);
        stegoPathField.setPrefWidth(420);
        messageArea.setPromptText("Введите текст для вложения или нажмите «Извлечь текст из вложения»...");
        messageArea.setPrefRowCount(4);

        HBox origRow = new HBox(8, new Label("Оригинал:"), originalPathField, browseOriginalBtn);
        HBox stegoRow = new HBox(8, new Label("Вложение:"), stegoPathField, browseStegoBtn);
        HBox actionsRow = new HBox(10, embedAndSaveBtn, extractBtn);

        VBox topPanel = new VBox(8, origRow, stegoRow, messageArea, actionsRow, statusLabel);
        topPanel.setPadding(new Insets(12));
        return topPanel;
    }

    /**
     * Создаёт сетку 2×2 с областями предпросмотра оригинала, стегоконтейнера и их LSB-плоскостей.
     *
     * @return сетка областей отображения изображений {@link GridPane}
     */
    private GridPane buildImagesGrid() {
        GridPane imagesGrid = new GridPane();
        imagesGrid.setHgap(12);
        imagesGrid.setVgap(10);
        imagesGrid.add(wrapTitled("Оригинал", originalView), 0, 0);
        imagesGrid.add(wrapTitled("Оригинал — только младшие биты", originalLsbView), 1, 0);
        imagesGrid.add(wrapTitled("С вложением", stegoView), 0, 1);
        imagesGrid.add(wrapTitled("С вложением — только младшие биты", stegoLsbView), 1, 1);
        return imagesGrid;
    }

    /**
     * Обрабатывает выбор и загрузку исходного BMP-файла контейнера.
     *
     * @param stage главное окно приложения
     */
    private void chooseOriginalFile(Stage stage) {
        File file = openBmpDialog(stage, "Выберите исходный BMP-файл");
        if (file == null) {
            return;
        }
        try {
            Path path = file.toPath();
            originalContainer = bmpCodec.readBmp(path);
            originalPathField.setText(path.toString());
            updatePreview(originalContainer, originalView, originalLsbView);
            statusLabel.setText("Загружен оригинал: " + file.getName());
        } catch (SteganographyException ex) {
            handleError("Ошибка загрузки оригинала", ex);
        }
    }

    /**
     * Обрабатывает выбор и загрузку BMP-файла со скрытым вложением.
     *
     * @param stage главное окно приложения
     */
    private void chooseStegoFile(Stage stage) {
        File file = openBmpDialog(stage, "Выберите BMP-файл с вложением");
        if (file == null) {
            return;
        }
        try {
            Path path = file.toPath();
            stegoContainer = bmpCodec.readBmp(path);
            stegoPathField.setText(path.toString());
            updatePreview(stegoContainer, stegoView, stegoLsbView);
            statusLabel.setText("Загружен файл с вложением: " + file.getName());
        } catch (SteganographyException ex) {
            handleError("Ошибка загрузки файла с вложением", ex);
        }
    }

    /**
     * Встраивает текст из поля ввода в исходный контейнер и сохраняет результирующий BMP-файл.
     *
     * @param stage главное окно приложения
     */
    private void embedAndSave(Stage stage) {
        try {
            if (originalContainer == null && !originalPathField.getText().isBlank()) {
                originalContainer = bmpCodec.readBmp(Path.of(originalPathField.getText().trim()));
            }
            BmpContainer embedded = stegoService.embedText(originalContainer, messageArea.getText());

            File outFile = saveBmpDialog(stage, "Сохранить BMP с вложением");
            if (outFile == null) {
                return;
            }

            Path outPath = outFile.toPath();
            bmpCodec.writeBmp(embedded, outPath);
            stegoContainer = embedded;
            stegoPathField.setText(outPath.toString());
            updatePreview(stegoContainer, stegoView, stegoLsbView);
            statusLabel.setText("Текст успешно вложен и сохранён в: " + outFile.getName());
        } catch (SteganographyException ex) {
            handleError("Ошибка при вложении текста", ex);
        }
    }

    /**
     * Извлекает скрытое текстовое сообщение из выбранного стегоконтейнера и выводит в интерфейс.
     */
    private void extractFromStego() {
        try {
            if (stegoContainer == null && !stegoPathField.getText().isBlank()) {
                stegoContainer = bmpCodec.readBmp(Path.of(stegoPathField.getText().trim()));
                updatePreview(stegoContainer, stegoView, stegoLsbView);
            }
            String extracted = stegoService.extractText(stegoContainer);
            messageArea.setText(extracted);
            statusLabel.setText("Текст успешно извлечён (" + extracted.length() + " симв.)");
        } catch (SteganographyException ex) {
            handleError("Ошибка при извлечении текста", ex);
        }
    }

    /**
     * Обновляет пару компонентов предпросмотра (обычное изображение и карту младших битов).
     *
     * @param container контейнер BMP для отрисовки
     * @param mainView  компонент для основного изображения
     * @param lsbView   компонент для отображения младших битов
     */
    private void updatePreview(BmpContainer container, ImageView mainView, ImageView lsbView) {
        mainView.setImage(visualizer.toImage(container));
        lsbView.setImage(visualizer.toLsbOnlyImage(container));
    }

    /**
     * Открывает диалог выбора существующего BMP-файла.
     *
     * @param stage главное окно приложения
     * @param title заголовок окна диалога
     * @return выбранный файл или {@code null}, если выбор отменён
     */
    private File openBmpDialog(Stage stage, String title) {
        FileChooser chooser = createBmpChooser(title);
        return chooser.showOpenDialog(stage);
    }

    /**
     * Открывает диалог сохранения BMP-файла.
     *
     * @param stage главное окно приложения
     * @param title заголовок окна диалога
     * @return выбранный путь файла или {@code null}, если сохранение отменено
     */
    private File saveBmpDialog(Stage stage, String title) {
        FileChooser chooser = createBmpChooser(title);
        return chooser.showSaveDialog(stage);
    }

    /**
     * Создаёт и настраивает диалог {@link FileChooser} с фильтром файлов формата BMP.
     *
     * @param title заголовок окна диалога
     * @return настроенный экземпляр {@link FileChooser}
     */
    private FileChooser createBmpChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("BMP Images (*.bmp)", "*.bmp"));
        return chooser;
    }

    /**
     * Создаёт компонент {@link ImageView} заданного размера с сохранением пропорций.
     *
     * @return настроенный компонент предпросмотра изображения
     */
    private ImageView createPreviewView() {
        ImageView view = new ImageView();
        view.setFitWidth(420);
        view.setFitHeight(240);
        view.setPreserveRatio(true);
        return view;
    }

    /**
     * Оборачивает компонент предпросмотра в контейнер {@link VBox} с подписью сверху.
     *
     * @param title текст подписи над изображением
     * @param view  компонент отображения изображения
     * @return контейнер с подписью и изображением
     */
    private VBox wrapTitled(String title, ImageView view) {
        VBox box = new VBox(4, new Label(title), view);
        box.setPadding(new Insets(6));
        return box;
    }

    /**
     * Логирует ошибку, обновляет строку состояния и показывает модальное окно ошибки.
     *
     * @param title заголовок диалогового окна ошибки
     * @param ex    возникшее стеганографическое исключение
     */
    private void handleError(String title, SteganographyException ex) {
        logger.error("{}: {}", title, ex.getMessage(), ex);
        statusLabel.setText("Ошибка: " + ex.getMessage());
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(ex.getMessage());
        alert.showAndWait();
    }
}