package com.hrm.api.shared.persistence;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Spring Data projection for {@code select x.someId as id, count(x) as total ... group by x.someId}. */
public interface IdCount {

    UUID getId();

    long getTotal();

    static Map<UUID, Long> toMap(Collection<? extends IdCount> rows) {
        return rows.stream().filter(r -> r.getId() != null)
            .collect(Collectors.toMap(IdCount::getId, IdCount::getTotal, Long::sum));
    }
}
