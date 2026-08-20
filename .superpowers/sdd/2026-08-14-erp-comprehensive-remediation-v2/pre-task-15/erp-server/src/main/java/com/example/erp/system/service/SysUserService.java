package com.example.erp.system.service;
import com.example.erp.common.PageQuery; import com.example.erp.common.PageResult; import com.example.erp.system.dto.SysUserRequest; import com.example.erp.system.vo.SysUserVO;
public interface SysUserService { PageResult<SysUserVO> list(PageQuery q); SysUserVO get(Long id); SysUserVO create(SysUserRequest r); SysUserVO update(Long id,SysUserRequest r); void delete(Long id); SysUserVO setStatus(Long id,String status); void resetPassword(Long id); }
