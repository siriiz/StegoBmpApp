package ru.sut.stego.service;

import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import ru.sut.stego.model.BmpContainer;

/**
 * Формирует изображения на основе пиксельных данных BMP,
 * включая визуализацию только младших битов (LSB).
 */
public class BitPlaneVisualizer {

    @FunctionalInterface
    private interface ChannelExtractor {
        int extract(byte pixelByte);
    }

    /**
     * Преобразует контейнер BMP в полноцветное изображение JavaFX.
     *
     * @param container контейнер BMP
     * @return готовое изображение для отображения
     */
    public WritableImage toImage(BmpContainer container) {
        return render(container, b -> b & 0xFF);
    }

    /**
     * Формирует визуализацию младших битов (LSB) каждого цветового канала.
     *
     * @param container контейнер BMP
     * @return контрастная карта младших битов
     */
    public WritableImage toLsbOnlyImage(BmpContainer container) {
        return render(container, b -> (b & 1) * 255);
    }

    /**
     * Выполняет построчный обход растра BMP с учётом выравнивания строк и перевёрнутого порядка строк.
     *
     * @param container контейнер BMP с пиксельными данными и метаданными
     * @param extractor функция преобразования байта канала в значение интенсивности (0..255)
     * @return сформированное изображение {@link WritableImage}
     */
    private WritableImage render(BmpContainer container, ChannelExtractor extractor) {
        int width = container.getWidth();
        int height = container.getHeight();
        WritableImage image = new WritableImage(width, height);
        PixelWriter writer = image.getPixelWriter();

        byte[] pixels = container.getPixelData();
        int bytesPerPixel = container.getBitsPerPixel() / 8;
        int rowStride = ((width * bytesPerPixel + 3) / 4) * 4;

        for (int y = 0; y < height; y++) {
            int srcY = height - 1 - y;
            for (int x = 0; x < width; x++) {
                int idx = srcY * rowStride + x * bytesPerPixel;
                if (idx + 2 < pixels.length) {
                    int b = extractor.extract(pixels[idx]);
                    int g = extractor.extract(pixels[idx + 1]);
                    int r = extractor.extract(pixels[idx + 2]);
                    int argb = (0xFF << 24) | (r << 16) | (g << 8) | b;
                    writer.setArgb(x, y, argb);
                }
            }
        }
        return image;
    }
}