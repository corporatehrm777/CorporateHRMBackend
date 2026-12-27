package com.hrm.api.shared.storage;

import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/** One upload rule set (size and content-type allowlist from {@code hrm.storage}) for every file upload. */
@Component
public class UploadPolicy {

    public record ValidatedUpload(String fileName, String contentType, long sizeBytes) {}

    private final long maxBytes;
    private final Set<String> allowedContentTypes;

    public UploadPolicy(HrmProperties properties) {
        this.maxBytes = properties.storage().maxDocumentBytes();
        this.allowedContentTypes = properties.storage().allowedContentTypes().stream()
            .map(t -> t.toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet());
    }

    public Result<ValidatedUpload> validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.failure(DomainError.validation("DOC-001", "A non-empty file is required."));
        }
        if (file.getSize() > maxBytes) {
            return Result.failure(DomainError.validation("DOC-002", "File exceeds the maximum size of " + (maxBytes / (1024 * 1024)) + " MB."));
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!allowedContentTypes.contains(contentType)) {
            return Result.failure(DomainError.validation("DOC-003", "File type '" + contentType + "' is not allowed."));
        }
        String name = file.getOriginalFilename() != null && !file.getOriginalFilename().isBlank()
            ? Path.of(file.getOriginalFilename()).getFileName().toString() : "document";
        return Result.success(new ValidatedUpload(name, contentType, file.getSize()));
    }
}
