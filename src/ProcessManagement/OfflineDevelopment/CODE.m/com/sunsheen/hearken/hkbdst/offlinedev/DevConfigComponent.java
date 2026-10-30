package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 离线开发 · 获取模块全局配置信息。
 *
 * <pre>
 * POST /data/DevConfig.json
 * {}
 * → { "hiveddl_connect_id": "hive_dw", "hiveddl_connect_name": "Hive数据仓库" }
 * </pre>
 */
@Service("DevConfigComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevConfigComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(DevConfigComponent.class);

    @Autowired
    private DevHiveDdlProperties hiveDdlProperties;

    @Autowired
    private DevDataPort dataPort;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevConfigComponent", memo = "离线开发：获取模块全局配置（如 HiveDDL 固定执行库）", type = "data")
    @Params({})
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "离线开发全局配置：hiveddl_connect_id / hiveddl_connect_name")
    })
    public Object run(Map param) {
        String hiveddlConnectId = hiveDdlProperties.getConnectId();
        String connectName = hiveddlConnectId;
        try {
            List<Map<String, Object>> connects = dataPort.select("DbConnect.selectConnect", new HashMap<>());
            for (Map<String, Object> conn : connects) {
                if (hiveddlConnectId.equalsIgnoreCase(DevValues.str(conn.get("connect_id")))) {
                    String name = DevValues.str(conn.get("connect_name"));
                    if (!name.isEmpty()) {
                        connectName = name;
                    }
                    break;
                }
            }
        } catch (Exception e) {
            logger.debug("查询数据连接列表用于匹配 HiveDDL 连接名失败，使用 connectId 兜底: {}", e.getMessage());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("hiveddl_connect_id", hiveddlConnectId);
        result.put("hiveddl_connect_name", connectName);
        return result;
    }
}
