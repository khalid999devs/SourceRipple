package io.sourceripple.dto.auth;

import io.sourceripple.dto.validation.MaxUtf8Bytes;
import io.sourceripple.entity.enums.RoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 320) String email,
        @NotBlank @Size(min = 10, message = "must be at least 10 characters") @MaxUtf8Bytes(72) String password,
        @NotBlank @Size(max = 100) String displayName,
        @NotNull RoleName accountType) {

    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + ", password=***, displayName=" + displayName + ", accountType="
                + accountType + "]";
    }
}
