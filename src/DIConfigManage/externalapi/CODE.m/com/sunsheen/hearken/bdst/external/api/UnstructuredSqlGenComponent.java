package com.sunsheen.hearken.bdst.external.api;

import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 非结构化数据按需获取默认 SQL 生成构件
 * 传入 rescatalog_id，拼接固定查询 SQL 返回 sqlString。
 * 请求方式 POST /data/UnstructuredSqlGen.json
 * 请求参数:
 *   rescatalog_id: 资料集ID（必填）
 * 返回: { sqlString: "SELECT * FROM bdst_rescatalog_file WHERE rescatalog_id = 'xxx'" }
 */
@Service("UnstructuredSqlGenComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class UnstructuredSqlGenComponent extends ABaseComponent {

    private static final String TARGET_TABLE = "bdst_rescatalog_file";

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "UnstructuredSqlGenComponent", memo = "非结构化数据按需获取默认SQL生成", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "包含 sqlString 的固定查询语句")
    })
    public Object run(Map param) {
        Object rescatalogIdObj = param.get("rescatalog_id");
        if (rescatalogIdObj == null || rescatalogIdObj.toString().trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }
        String rescatalogId = rescatalogIdObj.toString().trim();

        Map<String, Object> result = new HashMap<>();
        result.put("sqlString", "SELECT * FROM " + TARGET_TABLE + " WHERE rescatalog_id = '" + rescatalogId + "'");
        return result;
    }
}
