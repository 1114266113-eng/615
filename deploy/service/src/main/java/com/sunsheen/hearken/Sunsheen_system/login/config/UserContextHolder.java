package com.sunsheen.hearken.Sunsheen_system.login.config;

import cn.hutool.core.util.ObjectUtil;
import com.alibaba.druid.util.StringUtils;
import com.sunsheen.hearken.Sunsheen_system.login.common.enumdict.InheritanceSysUser;
import com.sunsheen.hearken.dev.api.SystemAdapter;
import com.sunsheen.hearken.dev.api.bean.SysUser;
import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.User;
import com.sunsheen.hearken.Sunsheen_system.login.service.UserService;
import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.HandlerMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户上下文管理器
 * 使用 userId 作为 key 存储用户信息，支持多线程环境下的用户信息获取
 */

@Component
public class UserContextHolder implements HandlerInterceptor, SystemAdapter {

    // 需要跳过的路径列表
    private static final List<String> EXCLUDE_URLS = Arrays.asList(
            "/login",
            "/logout",
            "/public/",
            "/health",
            "/swagger-ui/",
            "/v3/api-docs/",
            // 添加您需要跳过的路径
            "/sunsheen_system/service/data/GeneralDataBrowsing.json"
    );
    @Autowired
    private UserService userService;

    private static final Map<String, User> userContextMap = new ConcurrentHashMap<>();
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestUri = request.getRequestURI();

        // 1. 精确匹配
        if (EXCLUDE_URLS.contains(requestUri)) {
            return true;
        }
        if (StpUtil.isLogin()) {
            try {
                String userId = StpUtil.getLoginIdAsString();
                User  currentUser = userService.getById(userId);
                    if (currentUser != null) {
                        setUser(userId, currentUser);
                    }
            } catch (Exception e) {
                // 异常处理，不阻断请求
            }
        }
        return true;
    }
    /**
     * 设置用户信息到上下文中
     * @param userId 用户ID
     * @param user 用户对象
     */
    public static void setUser(String userId, User user) {
        if (userId != null && user != null) {
            userContextMap.put(userId, user);
        }
    }

    /**
     * 从上下文中获取用户信息
     * @param userId 用户ID
     * @return 用户对象
     */
    public static User getUser(String userId) {
        return userId != null ? userContextMap.get(userId) : null;
    }

    /**
     * 移除用户上下文
     * @param userId 用户ID
     */
    public static void removeUser(String userId) {
        if (userId != null) {
            userContextMap.remove(userId);
        }
    }

    /**
     * 清空所有用户上下文（通常在应用关闭时调用）
     */
    public static void clearAll() {
        userContextMap.clear();
    }

    @Override
    public SysUser getCurrentUser() {
        InheritanceSysUser sysUser = new InheritanceSysUser();
        try {
            String userId = StpUtil.getLoginIdAsString();
            if (ObjectUtil.isEmpty(userId)) {
                return sysUser;
            }
            User currentUser = getUser(userId);
            if (ObjectUtil.isNotEmpty(currentUser) && !StringUtils.isEmpty(currentUser.getName())) {
                sysUser.setAccount(currentUser.getAccount());
                sysUser.setName(currentUser.getName());
                sysUser.setId(currentUser.getId());
                sysUser.setPassword(currentUser.getPassword());
                sysUser.setDepartmentId(currentUser.getDepartmentId());
                sysUser.setDepartmentName(currentUser.getDepartmentName());
            }
            return sysUser;
        } catch (Exception e) {
            return sysUser;
        }
    }

    @Override
    public SysUser getUserByAccount(String account) {
        return null;
    }

    @Override
    public boolean isLogined() {
        return StpUtil.isLogin();
    }

    @Override
    public boolean doLogin(String account, String password) {
        return false;
    }

    @Override
    public boolean logout() {
        return false;
    }

    @Override
    public boolean doLoginByAccount(String account) {
        return false;
    }

    @Override
    public boolean isAdministrator() {
        return false;
    }

    @Override
    public Boolean password(String account, String oldPassword, String password) {
        return null;
    }

    @Override
    public Boolean resetPassword(String account, String password) {
        return null;
    }

    @Override
    public Boolean addUser(SysUser user) {
        return null;
    }

    @Override
    public List<SysUser> getAllUsers() {
        return null;
    }

    @Override
    public List<SysUser> getUserByName(String name) {
        return null;
    }

    @Override
    public List<SysUser> getUserLikeName(String name) {
        return null;
    }

    @Override
    public Boolean deleteUser(String account) {
        return null;
    }

    @Override
    public Boolean updateUser(SysUser user) {
        return null;
    }

    @Override
    public List<String> getUserRole() {
        return null;
    }

    @Override
    public List<String> getUserRoleByAccount(String account) {
        return null;
    }
}
