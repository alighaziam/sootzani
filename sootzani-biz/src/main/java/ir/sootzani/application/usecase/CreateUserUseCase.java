package ir.sootzani.application.usecase;

import ir.sootzani.application.service.UserRoleService;

import java.util.UUID;

public class CreateUserUseCase {
    private final UserRoleService userRoleService;

    public CreateUserUseCase(UserRoleService userRoleService) {
        this.userRoleService = userRoleService;
    }

    public UUID execute(String username, String rawPassword, String email) {
        return userRoleService.createUser(username, rawPassword, email);
    }
}



