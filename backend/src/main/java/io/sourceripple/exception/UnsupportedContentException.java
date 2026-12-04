package io.sourceripple.exception;

public class UnsupportedContentException extends ApiException {

    public UnsupportedContentException(String message) {
        super(ErrorCode.UNSUPPORTED_CONTENT, message);
    }
}
