package com.domain.shared.valueObjects.cpf;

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
class CPFTest {

    @Test
    void shouldNormalizeAndFormatValidCpf() {
        CPF cpf = new CPF("123.456.789-01");

        assertEquals("12345678901", cpf.value());
        assertEquals("12345678901", cpf.toString());
        assertEquals("123.456.789-01", cpf.getFormatted());
    }

    @Test
    void shouldStripNonDigitCharacters() {
        CPF cpf = new CPF("abc123-456/789 01xyz");

        assertEquals("12345678901", cpf.value());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "1234567890", "123456789012", "abcdefghijk"})
    void shouldRejectInvalidCpf(String rawCpf) {
        try (MockedStatic<Message> ignored = MessageMockSupport.mockMessageFormat()) {
            assertThrows(IllegalArgumentException.class, () -> new CPF(rawCpf));
        }
    }
}
