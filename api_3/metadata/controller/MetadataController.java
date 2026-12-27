package com.hrm.api.metadata.controller;

import com.hrm.api.metadata.dto.MetadataDtos.EnumCatalogDto;
import com.hrm.api.metadata.service.MetadataService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Reference data for any signed-in user (no business data, only the allowed values of fields). */
@RestController
@RequestMapping("/api/v1/metadata")
public class MetadataController {

    private final MetadataService metadata;

    public MetadataController(MetadataService metadata) {
        this.metadata = metadata;
    }

    @GetMapping("/enums")
    public EnumCatalogDto enums() {
        return metadata.enums();
    }
}
