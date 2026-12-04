package io.sourceripple.exception;

public class BadRequestException extends ApiException {

    public BadRequestException(ErrorCode code, String message) {
        super(code, message);
    }
}
