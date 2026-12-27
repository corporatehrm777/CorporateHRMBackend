package com.hrm.api.shared.storage;

import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import java.io.IOException;
import java.io.InputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * The single upload/download path for every feature (employee documents, regularization evidence,
 * resumes, receipts): validation by {@link UploadPolicy}, storage through {@link DocumentStorage} and
 * uniform failure handling.
 */
@Component
public class StoredFiles {

    private static final Logger log = LoggerFactory.getLogger(StoredFiles.class);

    /** Metadata to persist next to the opaque storage key. */
    public record StoredFile(String fileName, String contentType, long sizeBytes, String storageKey) {}

    /** A stored file opened for streaming to an authorized caller. */
    public record DownloadedFile(String fileName, String contentType, Resource content) {}

    private final UploadPolicy uploadPolicy;
    private final DocumentStorage storage;

    public StoredFiles(UploadPolicy uploadPolicy, DocumentStorage storage) {
        this.uploadPolicy = uploadPolicy;
        this.storage = storage;
    }

    public Result<StoredFile> store(String directory, MultipartFile file, DomainError onStorageFailure) {
        Result<UploadPolicy.ValidatedUpload> upload = uploadPolicy.validate(file);
        if (upload.isFailure()) {
            return upload.propagateFailure();
        }
        UploadPolicy.ValidatedUpload valid = upload.getValue();
        try (InputStream in = file.getInputStream()) {
            return Result.success(new StoredFile(valid.fileName(), valid.contentType(), valid.sizeBytes(),
                storage.store(directory, valid.fileName(), in)));
        } catch (IOException ex) {
            log.error("File storage failed under {}", directory, ex);
            return Result.failure(onStorageFailure);
        }
    }

    public Result<DownloadedFile> open(String fileName, String contentType, String storageKey, DomainError ifMissing) {
        if (storageKey == null || storageKey.isBlank()) {
            return Result.failure(ifMissing);
        }
        try {
            return Result.success(new DownloadedFile(fileName, contentType, storage.load(storageKey)));
        } catch (IOException ex) {
            log.warn("Stored file {} is missing", storageKey);
            return Result.failure(ifMissing);
        }
    }
}
