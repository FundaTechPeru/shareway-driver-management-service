package com.fundatech.shareway.drivermanagement.application;

/** The email provider rejected or did not answer the request; mapped to HTTP 503. */
public class EmailDeliveryException extends RuntimeException {

    public EmailDeliveryException(String message) {
        super(message);
    }

    public EmailDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
