package io.sourceripple.exception;

public class OrganizationNotFoundException extends NotFoundException {

    public OrganizationNotFoundException() {
        super("The organization was not found.");
    }
}
