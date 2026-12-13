package ru.sut.stego.model;

/**
 * Представление BMP-изображения: исходный заголовок и массив байтов данных.
 */
public class BmpContainer {
    private final byte[] header;
    private final byte[] pixelData;
    private final int width;
    private final int height;
    private final int bitsPerPixel;

    /**
     * Создаёт контейнер данных изображения BMP.
     *
     * @param header       байтовый массив заголовка
     * @param pixelData    байтовый массив пиксельных данных
     * @param width        ширина изображения в пикселях
     * @param height       высота изображения в пикселях
     * @param bitsPerPixel глубина цвета в битах на пиксель
     */
    public BmpContainer(byte[] header, byte[] pixelData, int width, int height, int bitsPerPixel) {
        this.header = header;
        this.pixelData = pixelData;
        this.width = width;
        this.height = height;
        this.bitsPerPixel = bitsPerPixel;
    }

    /**
     * Возвращает байтовый массив заголовка BMP.
     *
     * @return массив байтов заголовка
     */
    public byte[] getHeader() {
        return header;
    }

    /**
     * Возвращает байтовый массив пиксельных данных BMP.
     *
     * @return массив байтов пикселей
     */
    public byte[] getPixelData() {
        return pixelData;
    }

    /**
     * Возвращает ширину изображения в пикселях.
     *
     * @return ширина изображения
     */
    public int getWidth() {
        return width;
    }

    /**
     * Возвращает высоту изображения в пикселях.
     *
     * @return высота изображения
     */
    public int getHeight() {
        return height;
    }

    /**
     * Возвращает глубину цвета в битах на пиксель.
     *
     * @return количество бит на пиксель
     */
    public int getBitsPerPixel() {
        return bitsPerPixel;
    }
}