package com.thdc.sems.domain.common.exception;

/**
 * Exception thrown when the AI face-recognition service fails or returns
 * an error (unreachable service, bad image, no face detected, etc.).
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public class FaceRecognitionException extends DomainException {

    private static final String ERROR_CODE = "FACE_RECOGNITION_ERROR";

    public FaceRecognitionException(String message) {
        super(message, ERROR_CODE);
    }

    public FaceRecognitionException(String message, Throwable cause) {
        super(message, ERROR_CODE, cause);
    }
}
