package com.glowkid.crm.common;

import lombok.Data;

/**
 * 当前登录用户上下文。
 */
@Data
public class LoginUser {
    private Long id;
    private String username;
    private String realName;
    private Long deptId;
    private String roleCode;
    private Integer dataScope;
}
