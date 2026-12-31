package com.domain.shared;

import java.util.*;

public record SyncDiff<T>(
        Set<T> toAdd,
        Set<T> toRemove
) {
    public static <T> SyncDiff<T> compute(Collection<T> existing, Collection<T> desired) {
        Set<T> existingSet = existing == null ? Set.of() : new HashSet<>(existing);
        Set<T> desiredSet = desired == null ? Set.of() : new HashSet<>(desired);

        Set<T> toAdd = new HashSet<>(desiredSet);
        toAdd.removeAll(existingSet);

        Set<T> toRemove = new HashSet<>(existingSet);
        toRemove.removeAll(desiredSet);

        return new SyncDiff<>(toAdd, toRemove);
    }
}
