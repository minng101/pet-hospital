package com.pet.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pet.entity.SysUser;
import com.pet.mapper.SysUserMapper;
import com.pet.service.SysUserService;
import org.springframework.stereotype.Service;

/**
 * 用户业务实现。
 */
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {
}
