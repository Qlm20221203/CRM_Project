package com.glowkid.crm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.glowkid.crm.common.BizException;
import com.glowkid.crm.common.LoginUser;
import com.glowkid.crm.entity.SysUser;
import com.glowkid.crm.mapper.SysUserMapper;
import com.glowkid.crm.security.JwtUtil;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 登录认证与当前用户加载。
 */
@Service
public class AuthService {
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final JdbcTemplate jdbcTemplate;
    private final AuditService auditService;

    public AuthService(SysUserMapper userMapper, PasswordEncoder passwordEncoder, JwtUtil jwtUtil,
                       JdbcTemplate jdbcTemplate, AuditService auditService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.jdbcTemplate = jdbcTemplate;
        this.auditService = auditService;
    }

    public Map<String, Object> login(String username, String password) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null || user.getStatus() == null || user.getStatus() != 1
                || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BizException("账号或密码不正确");
        }
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);
        LoginUser loginUser = loadLoginUser(user.getId());
        auditService.log(user.getId(), "auth", "login", String.valueOf(user.getId()), "用户登录");
        Map<String, Object> data = new HashMap<>();
        data.put("token", jwtUtil.createToken(user.getId(), user.getUsername()));
        data.put("user", loginUser);
        return data;
    }

    public LoginUser loadLoginUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            return null;
        }
        List<Map<String, Object>> roles = jdbcTemplate.queryForList(
                "SELECT r.code, r.data_scope FROM sys_user_role ur JOIN sys_role r ON ur.role_id = r.id WHERE ur.user_id = ? LIMIT 1",
                userId);
        LoginUser loginUser = new LoginUser();
        loginUser.setId(user.getId());
        loginUser.setUsername(user.getUsername());
        loginUser.setRealName(user.getRealName());
        loginUser.setDeptId(user.getDeptId());
        if (!roles.isEmpty()) {
            loginUser.setRoleCode(String.valueOf(roles.get(0).get("code")));
            loginUser.setDataScope(((Number) roles.get(0).get("data_scope")).intValue());
        } else {
            loginUser.setRoleCode("SALES");
            loginUser.setDataScope(1);
        }
        return loginUser;
    }
}
