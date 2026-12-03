package ir.sootzani.interfaces.rest.dto;

public record ForgotPasswordResponse(
        boolean accepted,
        String resetToken
) {
}


