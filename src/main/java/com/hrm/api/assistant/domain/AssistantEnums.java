package com.hrm.api.assistant.domain;

public final class AssistantEnums {

    private AssistantEnums() {}

    /** {@code Generative}: answered by the configured model. {@code KnowledgeSearch}: matched articles only. */
    public enum AnswerMode { Generative, KnowledgeSearch }
}
