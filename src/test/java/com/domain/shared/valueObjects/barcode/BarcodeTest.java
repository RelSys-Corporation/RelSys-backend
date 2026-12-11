package com.domain.shared.valueObjects.barcode;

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
class BarcodeTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldGenerateTemporaryBarcodeWhenNullOrBlank(String raw) {
        Barcode barcode = new Barcode(raw);

        assertTrue(barcode.isTemporary());
        assertTrue(barcode.value().startsWith("TEMP-"));
        assertEquals(barcode.value(), barcode.toString());
    }

    @Test
    void shouldAcceptValid13CharBarcode() {
        Barcode barcode = new Barcode("7891234567890");

        assertFalse(barcode.isTemporary());
        assertEquals("7891234567890", barcode.value());
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "123456789012", "12345678901234"})
    void shouldRejectNonTemporaryBarcodeWithout13Chars(String raw) {
        try (MockedStatic<Message> ignored = MessageMockSupport.mockMessageFormat()) {
            assertThrows(IllegalArgumentException.class, () -> new Barcode(raw));
        }
    }

    @Test
    void shouldGenerateZeroPadded13CharBarcodeFromId() {
        Barcode barcode = Barcode.generateBarcode(42L);

        assertEquals("0000000000042", barcode.value());
        assertFalse(barcode.isTemporary());
    }

    @Test
    void shouldThrowIllegalStateWhenGeneratingBarcodeWithNullId() {
        try (MockedStatic<Message> ignored = MessageMockSupport.mockMessageFormat()) {
            assertThrows(IllegalStateException.class, () -> Barcode.generateBarcode(null));
        }
    }
}
