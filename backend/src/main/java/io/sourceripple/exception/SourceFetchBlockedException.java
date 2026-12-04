package io.sourceripple.exception;

public class SourceFetchBlockedException extends ApiException {

    public SourceFetchBlockedException(String message) {
        super(ErrorCode.SOURCE_FETCH_BLOCKED, message);
    }
}
