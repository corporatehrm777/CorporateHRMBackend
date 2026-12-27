package com.hrm.api.shared.storage;

import java.io.IOException;
import java.io.InputStream;
import org.springframework.core.io.Resource;

/**
 * Port for binary document storage. Features depend on this abstraction; the local file-system
 * adapter can be swapped for S3/Azure Blob without touching business code (Dependency Inversion).
 */
public interface DocumentStorage {

    /** Stores the content under {@code directory} and returns an opaque, relative storage key. */
    String store(String directory, String originalFileName, InputStream content) throws IOException;

    /** Opens a stored document for streaming. */
    Resource load(String storageKey) throws IOException;
}
