package com.example.erp.auth;

import com.example.erp.auth.dto.LoginRequest;
import com.example.erp.auth.dto.LoginResponse;
import com.example.erp.auth.dto.ChangePasswordRequest;
import com.example.erp.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) { return Result.success(authService.login(request)); }
    @PostMapping("/change-password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) { authService.changePassword(request); return Result.success(); }
}
