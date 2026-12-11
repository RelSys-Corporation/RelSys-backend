package com.domain.shared.valueObjects.cnpj;

import com.domain.system.message.Message;
import com.testsupport.MessageMockSupport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class CNPJTest {

    @Test
    void shouldNormalizeAndFormatNumericCnpj() {
        CNPJ cnpj = new CNPJ("12.345.678/0001-95");

        assertEquals("12345678000195", cnpj.value());
        assertEquals("12345678000195", cnpj.toString());
        assertEquals("12.345.678/0001-95", cnpj.getFormatted());
    }

    @Test
    void shouldNormalizeUppercaseAlphanumericCnpj() {
        CNPJ cnpj = new CNPJ("12.abc.345/0001-90");

        assertEquals("12ABC345000190", cnpj.value());
        assertEquals("12.ABC.345/0001-90", cnpj.getFormatted());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "1234567890123", "123456789012345"})
    void shouldRejectNullEmptyOrWrongLengthCnpj(String rawCnpj) {
        try (MockedStatic<Message> ignored = MessageMockSupport.mockMessageFormat()) {
            assertThrows(IllegalArgumentException.class, () -> new CNPJ(rawCnpj));
        }
    }

    @Test
    void shouldRejectNonNumericVerificationDigits() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> new CNPJ("123456789012AB")
        );
        assertTrue(ex.getMessage().contains("inválido"));
    }
}
