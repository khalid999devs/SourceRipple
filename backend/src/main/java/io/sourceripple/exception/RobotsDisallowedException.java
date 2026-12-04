package io.sourceripple.exception;

public class RobotsDisallowedException extends ApiException {

    public RobotsDisallowedException(String url) {
        super(ErrorCode.ROBOTS_DISALLOWED, "robots.txt does not allow SourceRippleBot to fetch " + url + ".");
    }
}
