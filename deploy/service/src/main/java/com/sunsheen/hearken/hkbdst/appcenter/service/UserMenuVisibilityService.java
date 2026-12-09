package com.sunsheen.hearken.hkbdst.appcenter.service;

import java.sql.Timestamp;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.hearken.component.login.dto.ResourceDTO;

/**
 * 页面显隐配置：以账号为维度记录需要隐藏的菜单资源。
 *
 * <p>菜单本身由用户资源与角色资源合并得到，本服务在此基础上记录「隐藏」覆盖，
 * 登录获取菜单时过滤掉被隐藏的菜单及其子菜单。
 */
@Service
public class UserMenuVisibilityService {

    /** 隐藏菜单记录表 */
    private static final String HIDDEN_TABLE = "TS_USER_MENU_HIDDEN";

    @Autowired
    private AppCenterRepository repo;

    private volatile boolean tableReady = false;

    private JdbcTemplate jdbc() {
        JdbcTemplate jt = repo.jdbc();
        ensureTable(jt);
        return jt;
    }

    private void ensureTable(JdbcTemplate jt) {
        if (tableReady) {
            return;
        }
        synchronized (this) {
            if (tableReady) {
                return;
            }
            try {
                Integer count = jt.queryForObject(
                        "SELECT COUNT(*) FROM USER_TABLES WHERE TABLE_NAME = ?", Integer.class, HIDDEN_TABLE);
                if (count == null || count == 0) {
                    jt.execute("CREATE TABLE " + HIDDEN_TABLE + " ("
                            + "ACCOUNT VARCHAR(64) NOT NULL, "
                            + "RESOURCE_ID VARCHAR(64) NOT NULL, "
                            + "CREATION_DATE TIMESTAMP, "
                            + "CONSTRAINT PK_" + HIDDEN_TABLE + " PRIMARY KEY (ACCOUNT, RESOURCE_ID))");
                }
            } catch (Exception e) {
                // 表已存在或并发创建时忽略，后续查询失败会在上层兜底
            }
            tableReady = true;
        }
    }

    /** 账号列表 */
    public List<Map<String, Object>> users(String keyword) {
        StringBuilder sql = new StringBuilder(
                "SELECT USER_ID, ACCOUNT, USER_NAME, USER_STATUS FROM TS_USER WHERE IS_DELETED = 0");
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (LOWER(ACCOUNT) LIKE ? OR LOWER(USER_NAME) LIKE ?)");
            String like = "%" + keyword.trim().toLowerCase() + "%";
            args.add(like);
            args.add(like);
        }
        sql.append(" ORDER BY ACCOUNT");
        List<Map<String, Object>> rows = jdbc().queryForList(sql.toString(), args.toArray());
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("user_id", AppCenterRepository.str(row.get("USER_ID")));
            item.put("account", AppCenterRepository.str(row.get("ACCOUNT")));
            item.put("user_name", AppCenterRepository.str(row.get("USER_NAME")));
            item.put("status", row.get("USER_STATUS"));
            result.add(item);
        }
        return result;
    }

    /** 账号当前可见菜单树（含隐藏标记） */
    public Map<String, Object> tree(String account) {
        if (account == null || account.trim().isEmpty()) {
            throw new RuntimeException("账号不能为空");
        }
        String acc = account.trim();
        JdbcTemplate jt = jdbc();
        List<Map<String, Object>> users = jt.queryForList(
                "SELECT USER_ID, USER_NAME FROM TS_USER WHERE ACCOUNT = ? AND IS_DELETED = 0", acc);
        if (users.isEmpty()) {
            throw new RuntimeException("账号不存在：" + acc);
        }
        String userId = AppCenterRepository.str(users.get(0).get("USER_ID"));
        String userName = AppCenterRepository.str(users.get(0).get("USER_NAME"));

        Set<String> ids = new LinkedHashSet<>();
        jt.query("SELECT RESOURCE_ID FROM TS_USER_RESOURCE WHERE USER_ID = ?",
                rs -> { ids.add(rs.getString(1)); }, userId);
        List<String> roleCodes = new ArrayList<>();
        jt.query("SELECT R.ROLE_CODE FROM TS_USER_ROLE UR JOIN TS_ROLE R ON R.ROLE_ID = UR.ROLE_ID "
                + "WHERE UR.USER_ID = ?", rs -> { roleCodes.add(rs.getString(1)); }, userId);
        if (roleCodes.isEmpty()) {
            roleCodes.add("R_USER");
        }
        String rolePlaceholders = String.join(",", Collections.nCopies(roleCodes.size(), "?"));
        jt.query("SELECT RESOURCE_ID FROM TS_ROLE_RESOURCE WHERE ROLE_CODE IN (" + rolePlaceholders + ")",
                rs -> { ids.add(rs.getString(1)); }, roleCodes.toArray());

        List<Map<String, Object>> resources = new ArrayList<>();
        if (!ids.isEmpty()) {
            String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
            resources = jt.queryForList("SELECT ID, TEXT, BELONGTO, SEQUENCE, GRADE FROM TS_RESOURCE "
                    + "WHERE ID IN (" + placeholders + ")", ids.toArray());
        }
        Map<String, String> parentMap = loadParentMap(jt);
        Set<String> storedHidden = loadHidden(jt, acc);
        Set<String> hidden = expand(storedHidden, parentMap);

        Map<String, Map<String, Object>> nodeMap = new LinkedHashMap<>();
        for (Map<String, Object> row : resources) {
            String id = AppCenterRepository.str(row.get("ID"));
            String label = AppCenterRepository.str(row.get("TEXT"));
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", id);
            node.put("label", label == null || label.isEmpty() ? id : label);
            node.put("parent_id", AppCenterRepository.str(row.get("BELONGTO")));
            node.put("seq", row.get("SEQUENCE"));
            node.put("grade", row.get("GRADE"));
            node.put("hidden", hidden.contains(id));
            node.put("children", new ArrayList<Map<String, Object>>());
            nodeMap.put(id, node);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (Map<String, Object> node : nodeMap.values()) {
            String parentId = (String) node.get("parent_id");
            Map<String, Object> parent = parentId == null || parentId.isEmpty() ? null : nodeMap.get(parentId);
            if (parent != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) parent.get("children");
                children.add(node);
            } else {
                roots.add(node);
            }
        }
        sortNodes(roots);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("account", acc);
        result.put("user_id", userId);
        result.put("user_name", userName);
        result.put("hidden_ids", new ArrayList<>(storedHidden));
        result.put("nodes", roots);
        return result;
    }

    /** 保存账号的隐藏菜单（父级隐藏时自动包含全部子菜单） */
    public Map<String, Object> saveHidden(String account, List<String> hiddenIds) {
        if (account == null || account.trim().isEmpty()) {
            throw new RuntimeException("账号不能为空");
        }
        String acc = account.trim();
        JdbcTemplate jt = jdbc();
        Integer userCount = jt.queryForObject(
                "SELECT COUNT(*) FROM TS_USER WHERE ACCOUNT = ? AND IS_DELETED = 0", Integer.class, acc);
        if (userCount == null || userCount == 0) {
            throw new RuntimeException("账号不存在：" + acc);
        }
        Map<String, String> parentMap = loadParentMap(jt);
        Set<String> requested = new LinkedHashSet<>();
        if (hiddenIds != null) {
            for (String id : hiddenIds) {
                if (id != null && parentMap.containsKey(id.trim())) {
                    requested.add(id.trim());
                }
            }
        }
        Set<String> expanded = expand(requested, parentMap);
        jt.update("DELETE FROM " + HIDDEN_TABLE + " WHERE ACCOUNT = ?", acc);
        Timestamp now = new Timestamp(System.currentTimeMillis());
        for (String resourceId : expanded) {
            jt.update("INSERT INTO " + HIDDEN_TABLE + " (ACCOUNT, RESOURCE_ID, CREATION_DATE) VALUES (?,?,?)",
                    acc, resourceId, now);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("account", acc);
        result.put("hidden_ids", new ArrayList<>(expanded));
        return result;
    }

    /**
     * 登录获取菜单时按账号过滤被隐藏的菜单。
     *
     * <p>任何异常都退回原始菜单，避免影响正常登录。
     */
    public List<ResourceDTO> filterHidden(String account, List<ResourceDTO> resources) {
        if (account == null || resources == null || resources.isEmpty()) {
            return resources;
        }
        try {
            JdbcTemplate jt = repo.jdbc();
            Integer tableCount = jt.queryForObject(
                    "SELECT COUNT(*) FROM USER_TABLES WHERE TABLE_NAME = ?", Integer.class, HIDDEN_TABLE);
            if (tableCount == null || tableCount == 0) {
                return resources;
            }
            Set<String> storedHidden = loadHidden(jt, account.trim());
            if (storedHidden.isEmpty()) {
                return resources;
            }
            Set<String> hidden = expand(storedHidden, loadParentMap(jt));
            List<ResourceDTO> visible = new ArrayList<>();
            for (ResourceDTO resource : resources) {
                if (resource == null || resource.getResourceId() == null
                        || !hidden.contains(resource.getResourceId())) {
                    visible.add(resource);
                }
            }
            return visible;
        } catch (Exception e) {
            return resources;
        }
    }

    private Map<String, String> loadParentMap(JdbcTemplate jt) {
        Map<String, String> parentMap = new HashMap<>();
        jt.query("SELECT ID, BELONGTO FROM TS_RESOURCE",
                rs -> { parentMap.put(rs.getString(1), rs.getString(2)); });
        return parentMap;
    }

    private Set<String> loadHidden(JdbcTemplate jt, String account) {
        Set<String> hidden = new LinkedHashSet<>();
        jt.query("SELECT RESOURCE_ID FROM " + HIDDEN_TABLE + " WHERE ACCOUNT = ?",
                rs -> { hidden.add(rs.getString(1)); }, account);
        return hidden;
    }

    /** 把隐藏节点扩展为其全部子孙节点 */
    private Set<String> expand(Set<String> seeds, Map<String, String> parentMap) {
        Set<String> result = new LinkedHashSet<>(seeds);
        if (seeds.isEmpty()) {
            return result;
        }
        Map<String, List<String>> children = new HashMap<>();
        parentMap.forEach((id, parentId) -> {
            if (parentId != null && !parentId.isEmpty()) {
                children.computeIfAbsent(parentId, key -> new ArrayList<>()).add(id);
            }
        });
        Deque<String> queue = new ArrayDeque<>(seeds);
        while (!queue.isEmpty()) {
            String id = queue.poll();
            for (String child : children.getOrDefault(id, Collections.emptyList())) {
                if (result.add(child)) {
                    queue.add(child);
                }
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private void sortNodes(List<Map<String, Object>> nodes) {
        nodes.sort((a, b) -> {
            long sa = sequenceOf(a.get("seq"));
            long sb = sequenceOf(b.get("seq"));
            if (sa != sb) {
                return Long.compare(sa, sb);
            }
            return String.valueOf(a.get("label")).compareTo(String.valueOf(b.get("label")));
        });
        for (Map<String, Object> node : nodes) {
            sortNodes((List<Map<String, Object>>) node.get("children"));
        }
    }

    private long sequenceOf(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception e) {
            return Long.MAX_VALUE;
        }
    }
}
