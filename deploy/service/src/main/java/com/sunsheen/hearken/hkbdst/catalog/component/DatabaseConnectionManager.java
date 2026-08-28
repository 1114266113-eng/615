package com.sunsheen.hearken.hkbdst.catalog.component;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.SQLException;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import org.springframework.stereotype.Component;

import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;

/**
 * 通用数据库连接管理器
 * 支持MySQL、Oracle、PostgreSQL、SQL Server等关系型数据库
 * 管理动态加载的数据库连接，支持连接缓存和复用
 * 支持空闲连接自动断开（默认30分钟）
 */
@Component
public class DatabaseConnectionManager {

    private final ConcurrentMap<String, Connection> connectionCache = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Long> lastAccessTime = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, URLClassLoader> classLoaderCache = new ConcurrentHashMap<>();

    // 空闲超时时间：30分钟（单位：毫秒）
    private static final long IDLE_TIMEOUT = 30 * 60 * 1000;
    // 检查间隔：5分钟
    private static final long CHECK_INTERVAL = 5 * 60 * 1000;

    private ScheduledExecutorService scheduler;

    /**
     * 初始化定时任务，定期检查空闲连接
     */
    @PostConstruct
    public void init() {
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "DatabaseConnection-IdleChecker");
            thread.setDaemon(true);
            return thread;
        });

        scheduler.scheduleWithFixedDelay(this::checkIdleConnections, CHECK_INTERVAL, CHECK_INTERVAL, TimeUnit.MILLISECONDS);
    }

    /**
     * 销毁时关闭所有连接和定时器
     */
    @PreDestroy
    public void destroy() {
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(60, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
            }
        }
        closeAllConnections();
    }

    /**
     * 检查并关闭空闲连接
     */
    private void checkIdleConnections() {
        long currentTime = System.currentTimeMillis();

        for (String cacheKey : lastAccessTime.keySet()) {
            Long lastAccess = lastAccessTime.get(cacheKey);
            if (lastAccess != null && (currentTime - lastAccess) > IDLE_TIMEOUT) {
                Connection connection = connectionCache.remove(cacheKey);
                if (connection != null) {
                    try {
                        if (!connection.isClosed()) {
                            connection.close();
                        }
                    } catch (SQLException e) {
                        // 忽略关闭异常
                    }
                }
                lastAccessTime.remove(cacheKey);
            }
        }
    }

    /**
     * 获取数据库连接（带缓存）
     *
     * @param driverPath      驱动包路径
     * @param driverClassName 驱动类名
     * @param url             数据库URL
     * @param username        用户名
     * @param password        密码
     * @return 数据库连接
     */
    public Connection getConnection(String driverPath, String driverClassName, String url, String username, String password) throws Exception {
        // 驱动路径与类名可能来自 DM/数据库字段并残留空白字符（换行、缩进），
        // 未清理会导致 new File(path) 抛 Illegal char、Class.forName 失败，故入口统一 trim
        if (driverPath != null) {
            driverPath = driverPath.trim();
        }
        if (driverClassName != null) {
            driverClassName = driverClassName.trim();
        }
        String cacheKey = generateCacheKey(driverPath, url, username);

        Connection connection = connectionCache.get(cacheKey);
        if (connection != null && !connection.isClosed()) {
            // 更新最后访问时间
            lastAccessTime.put(cacheKey, System.currentTimeMillis());
            return connection;
        }

        synchronized (this) {
            connection = connectionCache.get(cacheKey);
            if (connection != null && !connection.isClosed()) {
                lastAccessTime.put(cacheKey, System.currentTimeMillis());
                return connection;
            }

            connection = createConnection(driverPath, driverClassName, url, username, password);
            connectionCache.put(cacheKey, connection);
            lastAccessTime.put(cacheKey, System.currentTimeMillis());
            return connection;
        }
    }

    /**
     * 创建新的数据库连接
     */
    private Connection createConnection(String driverPath, String driverClassName, String url, String username, String password) throws Exception {
        File driverFile = new File(driverPath);
        if (!driverFile.exists()) {
            throw new RuntimeException("驱动文件不存在: " + driverPath);
        }

        URL driverUrl = driverFile.toURI().toURL();
        URLClassLoader classLoader = new URLClassLoader(new URL[]{driverUrl}, this.getClass().getClassLoader());

        Class<?> driverClass = Class.forName(driverClassName, true, classLoader);
        Driver driver = (Driver) driverClass.getDeclaredConstructor().newInstance();

        Properties props = new Properties();
        props.setProperty("user", username);
        props.setProperty("password", password);

        Connection connection = driver.connect(url, props);
        if (connection == null) {
            throw new RuntimeException("无法建立数据库连接");
        }

        return connection;
    }

    /**
     * 关闭指定连接
     */
    public void closeConnection(String driverPath, String url, String username) {
        String cacheKey = generateCacheKey(driverPath, url, username);
        Connection connection = connectionCache.remove(cacheKey);
        lastAccessTime.remove(cacheKey);
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                // 忽略关闭异常
            }
        }
    }

    /**
     * 关闭所有连接
     */
    public void closeAllConnections() {
        for (Connection connection : connectionCache.values()) {
            try {
                if (connection != null && !connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException e) {
                // 忽略关闭异常
            }
        }
        connectionCache.clear();
        lastAccessTime.clear();
        classLoaderCache.clear();
    }

    /**
     * 生成缓存Key
     */
    private String generateCacheKey(String driverPath, String url, String username) {
        return driverPath + "|" + url + "|" + username;
    }
}
