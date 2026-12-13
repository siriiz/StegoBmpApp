package ru.sut.stego.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.stego.exception.SteganographyException;
import ru.sut.stego.model.BmpContainer;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Сервис чтения, проверки и записи файлов формата BMP.
 */
public class BmpCodec {
    private static final Logger logger = LogManager.getLogger(BmpCodec.class);
    private static final int MIN_HEADER_SIZE = 54;
    private static final int OFFSET_DATA = 10;
    private static final int OFFSET_WIDTH = 18;
    private static final int OFFSET_HEIGHT = 22;
    private static final int OFFSET_BPP = 28;
    private static final int OFFSET_COMPRESSION = 30;

    /**
     * Считывает и проверяет BMP-файл с диска.
     *
     * @param path путь к BMP-файлу
     * @return контейнер с заголовком, пикселями и метаданными
     * @throws SteganographyException если файл не найден, повреждён или не поддерживается
     */
    public BmpContainer readBmp(Path path) throws SteganographyException {
        if (path == null || !Files.isRegularFile(path)) {
            throw new SteganographyException("Файл не найден: " + path);
        }

        try {
            byte[] allBytes = Files.readAllBytes(path);
            validateSignatureAndSize(allBytes);

            ByteBuffer buffer = ByteBuffer.wrap(allBytes).order(ByteOrder.LITTLE_ENDIAN);
            int dataOffset = buffer.getInt(OFFSET_DATA);
            int width = buffer.getInt(OFFSET_WIDTH);
            int height = Math.abs(buffer.getInt(OFFSET_HEIGHT));
            short bpp = buffer.getShort(OFFSET_BPP);
            int compression = buffer.getInt(OFFSET_COMPRESSION);

            validateBmpFormat(compression, bpp, dataOffset, allBytes.length);

            byte[] header = Arrays.copyOfRange(allBytes, 0, dataOffset);
            byte[] pixelData = Arrays.copyOfRange(allBytes, dataOffset, allBytes.length);

            logger.info("Загружен BMP: {}x{}, {} бит/пиксель, байт данных: {}",
                    width, height, bpp, pixelData.length);
            return new BmpContainer(header, pixelData, width, height, bpp);
        } catch (IOException e) {
            throw new SteganographyException("Ошибка чтения файла " + path, e);
        }
    }

    /**
     * Записывает содержимое контейнера BMP на диск.
     *
     * @param container контейнер BMP
     * @param outPath   путь сохранения файла
     * @throws SteganographyException при ошибке записи или некорректных аргументах
     */
    public void writeBmp(BmpContainer container, Path outPath) throws SteganographyException {
        if (container == null || outPath == null) {
            throw new SteganographyException("Не заданы данные изображения или путь сохранения");
        }

        try {
            byte[] header = container.getHeader();
            byte[] pixels = container.getPixelData();
            byte[] result = new byte[header.length + pixels.length];

            System.arraycopy(header, 0, result, 0, header.length);
            System.arraycopy(pixels, 0, result, header.length, pixels.length);

            if (outPath.getParent() != null) {
                Files.createDirectories(outPath.getParent());
            }
            Files.write(outPath, result);
            logger.info("Сохранён BMP-файл: {}", outPath);
        } catch (IOException e) {
            throw new SteganographyException("Ошибка сохранения файла " + outPath, e);
        }
    }

    /**
     * Проверяет минимальный размер файла и наличие сигнатуры BMP («BM»).
     *
     * @param bytes массив байтов загружаемого файла
     * @throws SteganographyException если файл слишком мал или не имеет сигнатуры «BM»
     */
    private void validateSignatureAndSize(byte[] bytes) throws SteganographyException {
        if (bytes.length < MIN_HEADER_SIZE) {
            throw new SteganographyException("Файл слишком мал для формата BMP");
        }
        if (bytes[0] != 'B' || bytes[1] != 'M') {
            throw new SteganographyException("Файл не является корректным BMP (отсутствует сигнатура BM)");
        }
    }

    /**
     * Проверяет отсутствие сжатия, поддерживаемую глубину цвета и корректность смещения пикселей.
     *
     * @param compression код сжатия из заголовка BMP
     * @param bpp         глубина цвета в битах на пиксель
     * @param dataOffset  смещение начала пиксельных данных от начала файла
     * @param totalLength общий размер файла в байтах
     * @throws SteganographyException если параметры BMP не поддерживаются или повреждены
     */
    private void validateBmpFormat(int compression, short bpp, int dataOffset, int totalLength)
            throws SteganographyException {
        if (compression != 0) {
            throw new SteganographyException("Сжатые BMP-файлы не поддерживаются (compression=" + compression + ")");
        }
        if (bpp != 24 && bpp != 32) {
            throw new SteganographyException("Поддерживаются только 24- и 32-битные BMP, получено: " + bpp);
        }
        if (dataOffset < MIN_HEADER_SIZE || dataOffset >= totalLength) {
            throw new SteganographyException("Некорректное смещение пиксельных данных (bfOffBits=" + dataOffset + ")");
        }
    }
}