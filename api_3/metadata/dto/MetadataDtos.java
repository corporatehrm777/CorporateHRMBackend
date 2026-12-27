package com.hrm.api.metadata.dto;

import com.hrm.api.shared.web.EnumLabels.Option;
import java.util.List;
import java.util.Map;

public final class MetadataDtos {

    private MetadataDtos() {}

    /** Every selectable value the UI needs, keyed by enum name, so no option list is hardcoded in the client. */
    public record EnumCatalogDto(Map<String, List<Option>> enums) {}
}
