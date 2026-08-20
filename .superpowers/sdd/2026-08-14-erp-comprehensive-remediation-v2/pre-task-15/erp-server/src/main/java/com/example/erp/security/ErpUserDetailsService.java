package com.example.erp.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.erp.system.entity.SysUser;
import com.example.erp.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ErpUserDetailsService implements UserDetailsService {
    private final SysUserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String username) {
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        if (user == null) throw new UsernameNotFoundException("用户不存在");
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        userMapper.findRoles(user.getId()).forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role)));
        userMapper.findPermissions(user.getId()).forEach(permission -> authorities.add(new SimpleGrantedAuthority(permission)));
        return new ErpUserPrincipal(
            user.getId(), user.getUsername(), user.getPasswordHash(), "ACTIVE".equals(user.getStatus()),
            List.copyOf(authorities)
        );
    }
}
