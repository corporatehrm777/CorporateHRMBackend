package com.hrm.api.attendance.service;

import com.hrm.api.shared.config.HrmProperties;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** Splits SQL IN-list work into configurable chunks below the database parameter limit. */
@Component
final class AttendanceBatcher {

    private final int chunkSize;

    AttendanceBatcher(HrmProperties properties) {
        this.chunkSize = properties.limits().inClauseChunkSize();
    }

    <T> List<List<T>> chunks(List<T> items) {
        List<List<T>> out = new ArrayList<>();
        for (int i = 0; i < items.size(); i += chunkSize) {
            out.add(items.subList(i, Math.min(items.size(), i + chunkSize)));
        }
        return out;
    }
}
