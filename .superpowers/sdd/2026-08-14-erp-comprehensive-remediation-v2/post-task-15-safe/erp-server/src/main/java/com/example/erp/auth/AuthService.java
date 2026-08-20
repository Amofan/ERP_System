package com.example.erp.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.erp.auth.dto.LoginRequest;
import com.example.erp.auth.dto.LoginResponse;
import com.example.erp.auth.dto.ChangePasswordRequest;
import com.example.erp.common.BusinessException;
import com.example.erp.common.CurrentUser;
import com.example.erp.security.JwtTokenProvider;
import com.example.erp.system.entity.SysUser;
import com.example.erp.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Value;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    @Value("${erp.security.force-initial-password-change:true}") private boolean forceInitialPasswordChange;
    @Value("${erp.security.initial-password:123456}") private String initialPassword;

    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, request.username()));
        var roles = userMapper.findRoles(user.getId());
        var permissions = userMapper.findPermissions(user.getId());
        var authorities = authentication.getAuthorities().stream().map(authority -> authority.getAuthority()).toList();
        LocalDateTime now = LocalDateTime.now();
        user.setLastLoginAt(now); user.setUpdatedAt(now); userMapper.updateById(user);
        boolean mustChangePassword = forceInitialPasswordChange && passwordEncoder.matches(initialPassword, user.getPasswordHash());
        String token = tokenProvider.createToken(user.getUsername(), authorities, user.getPasswordHash(), mustChangePassword);
        return new LoginResponse(token, tokenProvider.expirationSeconds(), mustChangePassword, new LoginResponse.UserInfo(user.getId(), user.getUsername(), user.getRealName(), roles, permissions));
    }

    public void changePassword(ChangePasswordRequest request) {
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, CurrentUser.username()));
        if (user == null || !passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) throw new BusinessException("原密码不正确");
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) throw new BusinessException("新密码不能与原密码相同");
        user.setPasswordHash(passwordEncoder.encode(request.newPassword())); user.setUpdatedAt(LocalDateTime.now()); userMapper.updateById(user);
    }
}
