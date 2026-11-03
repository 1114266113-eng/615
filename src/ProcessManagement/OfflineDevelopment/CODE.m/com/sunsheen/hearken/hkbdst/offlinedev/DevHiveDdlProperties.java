package com.sunsheen.hearken.hkbdst.offlinedev;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 离线开发 · HiveDDL / Hive 节点全局配置属性。
 *
 * <p>HiveDDL 建表节点与 Hive 节点的执行库由系统配置文件固定指定（两者用同一个库），
 * 前端编辑脚本时不再使用下拉选择。
 * 支持以下配置项（优先取 {@code dev.hiveddl.connect-id}，同时兼容 {@code hearken.offlinedev.hiveddl.connect-id}）：
 * <ul>
 *   <li>{@code dev.hiveddl.connect-id}：固定绑定的执行库连接 ID（对应 {@code db_config_connect.connect_id}）</li>
 * </ul>
 */
@Component("DevHiveDdlProperties")
public class DevHiveDdlProperties {

    private static final Logger logger = LoggerFactory.getLogger(DevHiveDdlProperties.class);

    @Value("${dev.hiveddl.connect-id:${hearken.offlinedev.hiveddl.connect-id:hive_dw}}")
    private String connectId;

    @PostConstruct
    public void init() {
        logger.info("离线开发 HiveDDL 节点固定执行库连接 ID 初始化: [{}]", getConnectId());
    }

    public String getConnectId() {
        if (connectId == null || connectId.trim().isEmpty()) {
            return "hive_dw";
        }
        return connectId.trim();
    }

    public void setConnectId(String connectId) {
        this.connectId = connectId;
    }
}
