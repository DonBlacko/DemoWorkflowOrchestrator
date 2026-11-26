package com.demoworkflow.orchestrator.domain;

public final class RequestException extends RuntimeException {

    public enum Kind {
        UNKNOWN_FLOW,
        DRAFT_NOT_FOUND,
        UNKNOWN_STEP,
        INVALID_REQUEST,
        STEP_NOT_REACHED,
        STEP_NOT_CURRENT,
        DRAFT_CLOSED,
        DRAFT_NOT_PENDING
    }

    private final Kind kind;

    public RequestException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
