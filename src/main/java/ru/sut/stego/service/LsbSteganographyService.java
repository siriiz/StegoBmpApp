package ru.sut.stego.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sut.stego.exception.SteganographyException;
import ru.sut.stego.model.BmpContainer;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Реализация алгоритма стеганографии НЗБ (LSB) для вложения и извлечения текста в BMP.
 */
public class LsbSteganographyService {
    private static final Logger logger = LogManager.getLogger(LsbSteganographyService.class);
    private static final int LENGTH_HEADER_BYTES = 4;
    private static final int BITS_PER_BYTE = 8;

    /**
     * Встраивает текстовое сообщение в младшие биты пиксельного массива BMP.
     *
     * @param source  исходный контейнер BMP
     * @param message текст сообщения в кодировке UTF-8
     * @return новый контейнер BMP с внедрённым сообщением
     * @throws SteganographyException при некорректном контейнере, пустом тексте или нехватке ёмкости
     */
    public BmpContainer embedText(BmpContainer source, String message) throws SteganographyException {
        if (source == null) {
            throw new SteganographyException("Исходное изображение не загружено");
        }
        if (message == null || message.isEmpty()) {
            throw new SteganographyException("Текст для вложения не должен быть пустым");
        }

        byte[] payload = buildPayload(message);
        byte[] pixels = Arrays.copyOf(source.getPixelData(), source.getPixelData().length);
        long requiredBits = (long) payload.length * BITS_PER_BYTE;

        if (requiredBits > pixels.length) {
            throw new SteganographyException(
                    "Недостаточно места в изображении: требуется " + requiredBits
                            + " бит, доступно " + pixels.length
            );
        }

        writePayloadToLsb(pixels, payload);
        int textBytesCount = payload.length - LENGTH_HEADER_BYTES;
        logger.info("Вложено {} байт текста ({} бит)", textBytesCount, requiredBits);

        return new BmpContainer(
                Arrays.copyOf(source.getHeader(), source.getHeader().length),
                pixels,
                source.getWidth(),
                source.getHeight(),
                source.getBitsPerPixel()
        );
    }

    /**
     * Извлекает текстовое сообщение из младших битов контейнера BMP.
     *
     * @param container контейнер BMP с возможным вложением
     * @return извлечённая строка в кодировке UTF-8
     * @throws SteganographyException если контейнер пуст, слишком мал или вложение не обнаружено
     */
    public String extractText(BmpContainer container) throws SteganographyException {
        if (container == null) {
            throw new SteganographyException("Изображение не загружено");
        }

        byte[] pixels = container.getPixelData();
        int headerBits = LENGTH_HEADER_BYTES * BITS_PER_BYTE;
        if (pixels.length < headerBits) {
            throw new SteganographyException("Изображение слишком мало для чтения заголовка длины");
        }

        byte[] lengthBytes = readBytesFromLsb(pixels, 0, LENGTH_HEADER_BYTES);
        int messageLength = ByteBuffer.wrap(lengthBytes).getInt();
        long maxPayloadBytes = (pixels.length / (long) BITS_PER_BYTE) - LENGTH_HEADER_BYTES;

        if (messageLength <= 0 || messageLength > maxPayloadBytes) {
            throw new SteganographyException(
                    "Вложение не обнаружено или данные повреждены (длина: " + messageLength + ")"
            );
        }

        byte[] textBytes = readBytesFromLsb(pixels, headerBits, messageLength);
        String result = new String(textBytes, StandardCharsets.UTF_8);
        logger.info("Извлечено {} байт текста", textBytes.length);
        return result;
    }

    /**
     * Формирует единый пакет полезной нагрузки: 4-байтовый размер текста в UTF-8 и сами байты текста.
     *
     * @param message исходное текстовое сообщение
     * @return массив байтов полезной нагрузки с префиксом длины
     */
    private byte[] buildPayload(String message) {
        byte[] textBytes = message.getBytes(StandardCharsets.UTF_8);
        byte[] lengthBytes = ByteBuffer.allocate(LENGTH_HEADER_BYTES).putInt(textBytes.length).array();
        byte[] payload = new byte[LENGTH_HEADER_BYTES + textBytes.length];
        System.arraycopy(lengthBytes, 0, payload, 0, LENGTH_HEADER_BYTES);
        System.arraycopy(textBytes, 0, payload, LENGTH_HEADER_BYTES, textBytes.length);
        return payload;
    }

    /**
     * Записывает биты полезной нагрузки в младшие биты массива пикселей (от старшего бита байта к младшему).
     *
     * @param pixels  модифицируемый массив байтов пиксельных данных
     * @param payload массив байтов полезной нагрузки вместе с заголовком длины
     */
    private void writePayloadToLsb(byte[] pixels, byte[] payload) {
        int bitCursor = 0;
        for (byte b : payload) {
            for (int bitIndex = 7; bitIndex >= 0; bitIndex--) {
                int bit = (b >> bitIndex) & 1;
                pixels[bitCursor] = setLeastSignificantBit(pixels[bitCursor], bit);
                bitCursor++;
            }
        }
    }

    /**
     * Считывает заданное число байтов из младших битов пиксельного массива начиная с указанного бита.
     *
     * @param pixels    массив байтов пиксельных данных
     * @param startBit  начальный индекс бита в массиве пикселей
     * @param byteCount количество байтов, которое необходимо восстановить
     * @return массив считанных байтов
     */
    private byte[] readBytesFromLsb(byte[] pixels, int startBit, int byteCount) {
        byte[] out = new byte[byteCount];
        int cursor = startBit;
        for (int i = 0; i < byteCount; i++) {
            int currentByte = 0;
            for (int bit = 0; bit < BITS_PER_BYTE; bit++) {
                int lsb = pixels[cursor++] & 1;
                currentByte = (currentByte << 1) | lsb;
            }
            out[i] = (byte) currentByte;
        }
        return out;
    }

    /**
     * Заменяет наименее значащий бит (0-й разряд) указанного байта на переданное значение бита.
     *
     * @param target исходный байт
     * @param bit    встраиваемый бит (0 или 1)
     * @return изменённый байт с обновлённым младшим битом
     */
    private byte setLeastSignificantBit(byte target, int bit) {
        int value = target & 0xFF;
        value = (value & 0xFE) | (bit & 1);
        return (byte) value;
    }
}