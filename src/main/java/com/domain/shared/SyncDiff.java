package com.domain.shared;

import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public record SyncDiff<T>(
        Set<T> desired,
        Set<T> toAdd,
        Set<T> toRemove
) {
    public static <T> SyncDiff<T> compute(
            Collection<T> existingIds,
            Collection<T> desiredIds,
            Message.Entity targetEntity
    ) {
        if (desiredIds == null) {
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, targetEntity));
        }

        Set<T> normalizedDesired = new LinkedHashSet<>();
        for (T id : desiredIds) {
            if (id == null) {
                throw new DomainException(Message.format(Message.Type.IDENTIFIER_ABSENT, targetEntity));
            }
            normalizedDesired.add(id);
        }

        Set<T> normalizedExisting = existingIds == null
                ? Collections.emptySet()
                : new LinkedHashSet<>(existingIds);

        Set<T> toAdd = new LinkedHashSet<>(normalizedDesired);
        toAdd.removeAll(normalizedExisting);

        Set<T> toRemove = new LinkedHashSet<>(normalizedExisting);
        toRemove.removeAll(normalizedDesired);

        return new SyncDiff<>(
                Collections.unmodifiableSet(normalizedDesired),
                Collections.unmodifiableSet(toAdd),
                Collections.unmodifiableSet(toRemove)
        );
    }
}
