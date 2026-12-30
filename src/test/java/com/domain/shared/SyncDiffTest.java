package com.domain.shared;

import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import com.testsupport.MessageMockSupport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class SyncDiffTest {

    @Test
    void shouldComputeAddRemoveAndKeepSimultaneously() {
        SyncDiff<Long> diff = SyncDiff.compute(
                List.of(1L, 2L, 4L),
                List.of(2L, 3L, 5L),
                Message.Entity.COMPANY
        );

        assertEquals(Set.of(2L, 3L, 5L), diff.desired());
        assertEquals(Set.of(3L, 5L), diff.toAdd());
        assertEquals(Set.of(1L, 4L), diff.toRemove());
    }

    @Test
    void shouldBeIdempotentWhenDesiredMatchesExisting() {
        SyncDiff<Long> diff = SyncDiff.compute(
                List.of(2L, 3L),
                List.of(3L, 2L),
                Message.Entity.PERMISSION
        );

        assertEquals(Set.of(2L, 3L), diff.desired());
        assertTrue(diff.toAdd().isEmpty());
        assertTrue(diff.toRemove().isEmpty());
    }

    @Test
    void shouldRemoveAllWhenDesiredIsEmpty() {
        SyncDiff<Long> diff = SyncDiff.compute(
                List.of(1L, 2L, 3L),
                List.of(),
                Message.Entity.COMPANY
        );

        assertTrue(diff.desired().isEmpty());
        assertTrue(diff.toAdd().isEmpty());
        assertEquals(Set.of(1L, 2L, 3L), diff.toRemove());
    }

    @Test
    void shouldDeduplicateDesiredIds() {
        SyncDiff<Long> diff = SyncDiff.compute(
                List.of(1L),
                List.of(1L, 2L, 2L, 3L, 3L),
                Message.Entity.COMPANY
        );

        assertEquals(Set.of(1L, 2L, 3L), diff.desired());
        assertEquals(Set.of(2L, 3L), diff.toAdd());
        assertTrue(diff.toRemove().isEmpty());
    }

    @Test
    void shouldHandleNullExistingIdsAsEmpty() {
        SyncDiff<Long> diff = SyncDiff.compute(
                null,
                List.of(10L, 20L),
                Message.Entity.PERMISSION
        );

        assertEquals(Set.of(10L, 20L), diff.toAdd());
        assertTrue(diff.toRemove().isEmpty());
    }

    @Test
    void shouldRejectNullDesiredCollection() {
        try (MockedStatic<Message> mocked = MessageMockSupport.mockMessageFormat()) {
            assertThrows(
                    DomainException.class,
                    () -> SyncDiff.compute(List.of(1L), null, Message.Entity.COMPANY)
            );
            mocked.verify(() -> Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.COMPANY));
        }
    }

    @Test
    void shouldRejectNullElementInsideDesiredCollection() {
        try (MockedStatic<Message> mocked = MessageMockSupport.mockMessageFormat()) {
            assertThrows(
                    DomainException.class,
                    () -> SyncDiff.compute(List.of(1L), Arrays.asList(1L, null, 2L), Message.Entity.PERMISSION)
            );
            mocked.verify(() -> Message.format(Message.Type.IDENTIFIER_ABSENT, Message.Entity.PERMISSION));
        }
    }
}
