package com.example.erp.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.erp.common.BusinessException;
import com.example.erp.common.PageQuery;
import com.example.erp.common.PageResult;
import com.example.erp.common.validation.ActiveStatus;
import com.example.erp.system.dto.SysUserRequest;
import com.example.erp.system.entity.SysUser;
import com.example.erp.system.mapper.SysUserMapper;
import com.example.erp.system.service.SysUserService;
import com.example.erp.system.vo.SysUserVO;
import com.example.erp.system.vo.SysUserVOAssembler;
import com.example.erp.common.vo.PageVOMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysUserServiceImpl implements SysUserService {
    private final SysUserMapper mapper; private final JdbcTemplate jdbc; private final PasswordEncoder passwordEncoder;
    public PageResult<SysUserVO> list(PageQuery q) {
        PageResult<SysUser> page = PageResult.of(mapper.selectPageWithDetails(new Page<>(q.getPage(), q.getPageSize()), q));
        List<Long> userIds = page.records().stream().map(SysUser::getId).toList();
        if (userIds.isEmpty()) return PageVOMapper.map(page, user -> toVO(user, List.of(), List.of()));
        Map<Long, List<SysUserMapper.UserRoleProjection>> rolesByUser = mapper.findActiveRoles(userIds).stream()
            .collect(Collectors.groupingBy(SysUserMapper.UserRoleProjection::userId));
        Map<Long, List<SysUserMapper.UserPermissionProjection>> permissionsByUser = mapper.findActivePermissions(userIds).stream()
            .collect(Collectors.groupingBy(SysUserMapper.UserPermissionProjection::userId));
        return PageVOMapper.map(page, user -> toVO(
            user,
            rolesByUser.getOrDefault(user.getId(), Collections.emptyList()),
            permissionsByUser.getOrDefault(user.getId(), Collections.emptyList())
        ));
    }
    public SysUserVO get(Long id) {
        SysUser user = required(id);
        user.setDepartment(departmentName(user.getDeptId()));
        return toVO(user, mapper.findActiveRoles(List.of(id)), mapper.findActivePermissions(List.of(id)));
    }
    @Transactional public SysUserVO create(SysUserRequest r) {
        if (mapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, r.username())) > 0) throw new BusinessException("用户名已存在");
        SysUser user = new SysUser(); user.setStatus(ActiveStatus.ACTIVE.name()); apply(user, r); user.setPasswordHash(passwordEncoder.encode("123456")); mapper.insert(user); assignRole(user.getId(), r.roleId()); return get(user.getId());
    }
    @Transactional public SysUserVO update(Long id, SysUserRequest r) {
        SysUser user = required(id); long duplicate = mapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, r.username()).ne(SysUser::getId, id)); if (duplicate > 0) throw new BusinessException("用户名已存在");
        apply(user, r); user.setUpdatedAt(LocalDateTime.now()); mapper.updateById(user); assignRole(id, r.roleId()); return get(id);
    }
    @Transactional public void delete(Long id) { SysUser user=required(id); if("admin".equals(user.getUsername())) throw new BusinessException("不能删除默认管理员"); jdbc.update("DELETE FROM sys_user_role WHERE user_id=?",id); mapper.deleteById(id); }
    @Transactional public SysUserVO setStatus(Long id,String status){SysUser user=required(id);if("admin".equals(user.getUsername())&&"DISABLED".equals(status))throw new BusinessException("不能停用默认管理员");user.setStatus(status);user.setUpdatedAt(LocalDateTime.now());mapper.updateById(user);return get(id);}
    @Transactional public void resetPassword(Long id){SysUser user=required(id);user.setPasswordHash(passwordEncoder.encode("123456"));user.setUpdatedAt(LocalDateTime.now());mapper.updateById(user);}
    private void apply(SysUser user, SysUserRequest request) {
        user.setUsername(request.username());
        user.setRealName(request.realName());
        user.setPhone(request.phone());
        user.setStatus((request.status() == null ? ActiveStatus.ACTIVE : request.status()).name());
        Long departmentId = jdbc.query(
            "SELECT id FROM sys_department WHERE id=?",
            resultSet -> resultSet.next() ? resultSet.getLong(1) : null,
            request.departmentId()
        );
        if (departmentId == null) throw new BusinessException("部门不存在");
        user.setDeptId(departmentId);
    }
    private void assignRole(Long userId, Long requestedRoleId) {
        Long roleId = jdbc.query(
            "SELECT id FROM sys_role WHERE id=? AND status='ACTIVE'",
            resultSet -> resultSet.next() ? resultSet.getLong(1) : null,
            requestedRoleId
        );
        if (roleId == null) throw new BusinessException("角色不存在或已停用");
        jdbc.update("DELETE FROM sys_user_role WHERE user_id=?", userId);
        jdbc.update("INSERT INTO sys_user_role(user_id,role_id) VALUES(?,?)", userId, roleId);
    }
    private SysUserVO toVO(SysUser user, List<SysUserMapper.UserRoleProjection> roleRows, List<SysUserMapper.UserPermissionProjection> permissionRows) {
        SysUserMapper.UserRoleProjection primaryRole = roleRows.isEmpty() ? null : roleRows.get(0);
        List<String> roles = roleRows.stream().map(SysUserMapper.UserRoleProjection::roleCode).toList();
        List<String> permissions = permissionRows.stream().map(SysUserMapper.UserPermissionProjection::permissionCode).toList();
        return SysUserVOAssembler.from(
            user,
            primaryRole == null ? null : primaryRole.roleId(),
            primaryRole == null ? null : primaryRole.roleCode(),
            primaryRole == null ? null : primaryRole.roleName(),
            roles,
            permissions
        );
    }
    private String departmentName(Long departmentId){if(departmentId==null)return null;return jdbc.query("SELECT dept_name FROM sys_department WHERE id=?",rs->rs.next()?rs.getString(1):null,departmentId);}
    private SysUser required(Long id){SysUser user=mapper.selectById(id);if(user==null)throw new BusinessException("用户不存在");return user;}
}
