package com.flowinter.integration.hermes;

public class HermesClientException extends RuntimeException {

    public HermesClientException(String message) {
        super(message);
    }

    public HermesClientException(String message, Throwable cause) {
        super(message, cause);
    }
}
