package com.hrm.api.auth.controller;

import com.hrm.api.auth.dto.AuthDtos.AuthTokenResponse;
import com.hrm.api.auth.dto.AuthDtos.AuthUserDto;
import com.hrm.api.auth.dto.AuthDtos.ChangePasswordRequest;
import com.hrm.api.auth.dto.AuthDtos.LoginRequest;
import com.hrm.api.auth.dto.AuthDtos.RefreshTokenRequest;
import com.hrm.api.auth.service.AuthService;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthTokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResultResponseMapper.toResponse(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthTokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResultResponseMapper.toResponse(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody(required = false) RefreshTokenRequest request) {
        return ResultResponseMapper.toResponse(authService.logout(request != null ? request.refreshToken() : null));
    }

    @GetMapping("/me")
    public ResponseEntity<AuthUserDto> me() {
        return ResultResponseMapper.toResponse(authService.getMe());
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        return ResultResponseMapper.toResponse(authService.changePassword(request));
    }
}
