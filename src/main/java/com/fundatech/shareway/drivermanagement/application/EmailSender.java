package com.fundatech.shareway.drivermanagement.application;

/**
 * Port for sending transactional email. Implementations must never log the code outside development.
 */
public interface EmailSender {

    /**
     * Sends a one-time code.
     *
     * @throws EmailDeliveryException when the message could not be handed to the email provider
     */
    void send(VerificationEmail email);
}
