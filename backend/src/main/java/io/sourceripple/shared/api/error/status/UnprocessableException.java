package io.sourceripple.shared.api.error.status;

import io.sourceripple.shared.api.ErrorCode;
import io.sourceripple.shared.api.error.ApiException;

public class UnprocessableException extends ApiException {

    public UnprocessableException(ErrorCode code, String message) {
        super(code, message);
    }
}
