package com.example.erp.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.erp.common.PageQuery;
import com.example.erp.system.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
    @Select("SELECT r.role_code FROM sys_role r JOIN sys_user_role ur ON ur.role_id=r.id WHERE ur.user_id=#{userId} AND r.status='ACTIVE' ORDER BY r.id")
    List<String> findRoles(@Param("userId") Long userId);

    @Select("SELECT DISTINCT p.permission_code FROM sys_permission p JOIN sys_role_permission rp ON rp.permission_id=p.id JOIN sys_role r ON r.id=rp.role_id AND r.status='ACTIVE' JOIN sys_user_role ur ON ur.role_id=r.id WHERE ur.user_id=#{userId} ORDER BY p.permission_code")
    List<String> findPermissions(@Param("userId") Long userId);

    @Select("""
      <script>
      SELECT ur.user_id, r.id AS role_id, r.role_code, r.role_name
      FROM sys_user_role ur
      JOIN sys_role r ON r.id=ur.role_id AND r.status='ACTIVE'
      WHERE ur.user_id IN
      <foreach collection='userIds' item='userId' open='(' separator=',' close=')'>#{userId}</foreach>
      ORDER BY ur.user_id, r.id
      </script>
      """)
    List<UserRoleProjection> findActiveRoles(@Param("userIds") List<Long> userIds);

    @Select("""
      <script>
      SELECT DISTINCT ur.user_id, p.permission_code
      FROM sys_user_role ur
      JOIN sys_role r ON r.id=ur.role_id AND r.status='ACTIVE'
      JOIN sys_role_permission rp ON rp.role_id=r.id
      JOIN sys_permission p ON p.id=rp.permission_id
      WHERE ur.user_id IN
      <foreach collection='userIds' item='userId' open='(' separator=',' close=')'>#{userId}</foreach>
      ORDER BY ur.user_id, p.permission_code
      </script>
      """)
    List<UserPermissionProjection> findActivePermissions(@Param("userIds") List<Long> userIds);

    @Select("""
      <script>SELECT u.*, d.dept_name AS department FROM sys_user u
      LEFT JOIN sys_department d ON d.id=u.dept_id
      <where><if test='q.username != null and q.username != \"\"'>AND u.username LIKE CONCAT('%',#{q.username},'%')</if><if test='q.realName != null and q.realName != \"\"'>AND u.real_name LIKE CONCAT('%',#{q.realName},'%')</if><if test='q.phone != null and q.phone != \"\"'>AND u.phone LIKE CONCAT('%',#{q.phone},'%')</if><if test='q.status != null and q.status != \"\"'>AND u.status=#{q.status}</if><if test='q.keyword != null and q.keyword != \"\"'>AND (u.username LIKE CONCAT('%',#{q.keyword},'%') OR u.real_name LIKE CONCAT('%',#{q.keyword},'%'))</if></where> ORDER BY u.id
      </script>
      """)
    IPage<SysUser> selectPageWithDetails(Page<SysUser> page, @Param("q") PageQuery query);

    record UserRoleProjection(Long userId, Long roleId, String roleCode, String roleName) {}

    record UserPermissionProjection(Long userId, String permissionCode) {}
}
