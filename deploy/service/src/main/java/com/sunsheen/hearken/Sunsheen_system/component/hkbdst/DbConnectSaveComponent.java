package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import cn.hutool.core.util.IdUtil;
import lombok.extern.slf4j.Slf4j;

/**
 * 数据源连接保存构件（连接主表 + 可查看人员权限，同一事务）。
 *
 * <p>前端调用：{@code POST /data/DbConnectSave.json}
 * <p>入参：{@code {mode:"add"|"edit", connect_id?:string, main:{...连接字段}, user_ids:[人员ID]}}
 * <p>返回：{@code {connect_id:"..."}}
 *
 * <p>新增时 connect_id 由后端雪花算法生成，保证随后写入权限绑定表时能拿到同一个ID。
 */
@Slf4j
@Service("DbConnectSaveComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class DbConnectSaveComponent extends ABaseComponent {

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "DbConnectSaveComponent", memo = "数据源连接保存(含可查看人员权限)", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "mode", comment = "add 新增 / edit 编辑；为空时按 connect_id 是否存在判断"),
            @ParamItem(type = "java.lang.String", name = "connect_id", comment = "连接ID；新增时为空由后端生成"),
            @ParamItem(type = "java.util.Map", name = "main", comment = "连接字段：connect_name/database_type/storage_type/db_server_ip/db_server_port/db_schema/db_public/db_username/db_password/db_classify/database_driver/database_driver_jar/url_config"),
            @ParamItem(type = "java.util.List", name = "user_ids", comment = "可查看该连接的人员ID列表（ts_user.user_id）")
    })
    @Returns({@ReturnItem(type = "java.util.Map", name = "result", comment = "{connect_id}")})
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Object run(Map param) {
        String mode = str(param.get("mode"));
        String connectId = str(param.get("connect_id"));
        Map<String, Object> main = (Map<String, Object>) param.get("main");
        if (main == null) {
            main = new HashMap<>();
        }
        List<String> userIds = asStringList(param.get("user_ids"));

        boolean isAdd = "add".equalsIgnoreCase(mode) || connectId.isEmpty();
        if (isAdd) {
            if (connectId.isEmpty()) {
                connectId = IdUtil.getSnowflakeNextIdStr();
            }
            main.put("connect_id", connectId);
            save(main, "DbConnect.insertConnect");
        } else {
            main.put("connect_id", connectId);
            save(main, "DbConnect.updateConnect");
        }

        // 可查看人员：先清后插，保证与本次提交完全一致
        Map<String, Object> deleteData = new HashMap<>();
        deleteData.put("connect_id", connectId);
        save(deleteData, "DbConnect.deleteConnectUser");

        if (!userIds.isEmpty()) {
            List<Map<String, Object>> rows = new ArrayList<>();
            for (String userId : userIds) {
                Map<String, Object> row = new HashMap<>();
                row.put("connect_id", connectId);
                row.put("user_id", userId);
                rows.add(row);
            }
            save(rows, "DbConnect.insertConnectUser");
        }

        log.info("保存数据源连接 connect_id={}，绑定人员 {} 人", connectId, userIds.size());
        Map<String, Object> result = new HashMap<>();
        result.put("connect_id", connectId);
        return result;
    }

    /** 调用数据映射保存（data 为单条 Map 或批量 List） */
    private Object save(Object data, String dataId) {
        Map<String, Object> params = new HashMap<>();
        params.put("dataId", dataId);
        params.put("data", data);
        return saveData.run(params);
    }

    /** 人员ID列表去空去重，保持前端选择顺序 */
    private List<String> asStringList(Object value) {
        Set<String> result = new LinkedHashSet<>();
        if (value instanceof List) {
            for (Object item : (List) value) {
                String id = str(item);
                if (!id.isEmpty()) {
                    result.add(id);
                }
            }
        } else {
            String id = str(value);
            if (!id.isEmpty()) {
                result.add(id);
            }
        }
        return new ArrayList<>(result);
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
