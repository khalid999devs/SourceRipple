package io.sourceripple.exception;

public class UnprocessableException extends ApiException {

    public UnprocessableException(ErrorCode code, String message) {
        super(code, message);
    }
}
