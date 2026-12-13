package ru.sut.stego;

import org.junit.jupiter.api.Test;
import ru.sut.stego.exception.SteganographyException;
import ru.sut.stego.model.BmpContainer;
import ru.sut.stego.service.LsbSteganographyService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LsbSteganographyServiceTest {

    private final LsbSteganographyService service = new LsbSteganographyService();

    @Test
    void embedAndExtract_validText_returnsExactMessage() throws SteganographyException {
        BmpContainer container = new BmpContainer(new byte[54], new byte[2000], 20, 20, 24);
        String secret = "Секретное сообщение для курсовой работы № 26!";

        BmpContainer stego = service.embedText(container, secret);
        String extracted = service.extractText(stego);

        assertEquals(secret, extracted);
    }

    @Test
    void embedText_messageTooLarge_throwsException() {
        BmpContainer tiny = new BmpContainer(new byte[54], new byte[40], 2, 2, 24);
        assertThrows(SteganographyException.class, () -> service.embedText(tiny, "Слишком длинный текст"));
    }

    @Test
    void embedText_emptyMessage_throwsException() {
        BmpContainer container = new BmpContainer(new byte[54], new byte[500], 10, 10, 24);
        assertThrows(SteganographyException.class, () -> service.embedText(container, ""));
    }

    @Test
    void extractText_cleanImageWithoutPayload_throwsException() {
        BmpContainer clean = new BmpContainer(new byte[54], new byte[500], 10, 10, 24);
        assertThrows(SteganographyException.class, () -> service.extractText(clean));
    }
}