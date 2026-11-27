package com.fatec.lojinha.dto;

public final class AuthDtos {
    private AuthDtos() {}
    public record RegisterRequest(String name, String cpf, String email, String password) {}
    public record LoginRequest(String email, String password) {}
    public record UserResponse(Integer id, String name, String email, boolean admin) {}
    public record AuthResponse(String token, UserResponse user) {}
    public record ApiMessage(String message) {}
}
