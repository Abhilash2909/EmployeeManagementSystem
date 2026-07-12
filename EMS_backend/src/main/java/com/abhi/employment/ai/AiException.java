package com.abhi.employment.ai;

/**
 * Thrown when the AI/LLM backend (Ollama) is unreachable or returns an
 * unusable response. Mapped to HTTP 503 by the global exception handler.
 */
public class AiException extends RuntimeException {
    public AiException(String message) {
        super(message);
    }

    public AiException(String message, Throwable cause) {
        super(message, cause);
    }
}
