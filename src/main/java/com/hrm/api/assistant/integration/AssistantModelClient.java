package com.hrm.api.assistant.integration;

import com.hrm.api.shared.domain.Result;

/** Port to a text-generation model; adapters translate to a vendor protocol. */
public interface AssistantModelClient {

    /** Completes {@code userPrompt} under {@code systemPrompt}; failures are external-integration errors. */
    Result<String> complete(String systemPrompt, String userPrompt);
}
