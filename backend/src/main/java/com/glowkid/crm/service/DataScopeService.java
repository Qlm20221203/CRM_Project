package com.glowkid.crm.service;

import com.glowkid.crm.common.BizException;
import com.glowkid.crm.common.LoginUser;
import com.glowkid.crm.common.UserContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 按角色计算可见负责人范围：业务员本人、主管本部门、管理员全部。
 */
@Service
public class DataScopeService {
    private final JdbcTemplate jdbcTemplate;

    public DataScopeService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public LoginUser requireUser() {
        LoginUser user = UserContext.get();
        if (user == null) {
            throw new BizException("请先登录");
        }
        return user;
    }

    public boolean isAdmin() {
        return "ADMIN".equals(requireUser().getRoleCode());
    }

    public boolean isManagerOrAdmin() {
        String role = requireUser().getRoleCode();
        return "ADMIN".equals(role) || "MANAGER".equals(role);
    }

    /**
     * 返回可见 owner_id 列表；管理员返回 null 表示不过滤。
     */
    public List<Long> visibleOwnerIds() {
        LoginUser user = requireUser();
        if (user.getDataScope() != null && user.getDataScope() >= 3) {
            return null;
        }
        if (user.getDataScope() != null && user.getDataScope() == 2) {
            return jdbcTemplate.query("SELECT id FROM sys_user WHERE dept_id = ?",
                    (rs, i) -> rs.getLong(1), user.getDeptId());
        }
        List<Long> ids = new ArrayList<>();
        ids.add(user.getId());
        return ids;
    }

    public String ownerSql(String column, List<Object> args) {
        List<Long> ids = visibleOwnerIds();
        if (ids == null) {
            return " 1=1 ";
        }
        if (ids.isEmpty()) {
            return " 1=0 ";
        }
        StringBuilder sb = new StringBuilder(column).append(" IN (");
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('?');
            args.add(ids.get(i));
        }
        sb.append(") ");
        return sb.toString();
    }
}
