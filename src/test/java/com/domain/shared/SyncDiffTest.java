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
                List.of(2L, 3L, 5L)
        );

        assertEquals(Set.of(3L, 5L), diff.toAdd());
        assertEquals(Set.of(1L, 4L), diff.toRemove());
    }

    @Test
    void shouldBeIdempotentWhenDesiredMatchesExisting() {
        SyncDiff<Long> diff = SyncDiff.compute(
                List.of(2L, 3L),
                List.of(3L, 2L)
        );

        assertTrue(diff.toAdd().isEmpty());
        assertTrue(diff.toRemove().isEmpty());
    }

    @Test
    void shouldRemoveAllWhenDesiredIsEmpty() {
        SyncDiff<Long> diff = SyncDiff.compute(
                List.of(1L, 2L, 3L),
                List.of()
        );

        assertTrue(diff.toAdd().isEmpty());
        assertEquals(Set.of(1L, 2L, 3L), diff.toRemove());
    }

    @Test
    void shouldDeduplicateDesiredIds() {
        SyncDiff<Long> diff = SyncDiff.compute(
                List.of(1L),
                List.of(1L, 2L, 2L, 3L, 3L)
        );

        assertEquals(Set.of(2L, 3L), diff.toAdd());
        assertTrue(diff.toRemove().isEmpty());
    }

    @Test
    void shouldHandleNullExistingIdsAsEmpty() {
        SyncDiff<Long> diff = SyncDiff.compute(
                null,
                List.of(10L, 20L)
        );

        assertEquals(Set.of(10L, 20L), diff.toAdd());
        assertTrue(diff.toRemove().isEmpty());
    }
}
