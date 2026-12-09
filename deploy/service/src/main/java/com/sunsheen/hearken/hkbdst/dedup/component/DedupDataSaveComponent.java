package com.sunsheen.hearken.hkbdst.dedup.component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunsheen.hearken.hkbdst.dedup.service.DedupJsonTableService;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 清洗数据保存构件：接收大模型清洗后的 JSON 数据，写入清洗结果表。
 *
 * <p>供流程中的「服务」节点作为保存 URL 调用：
 * POST /data/DedupDataSave.json，请求体 {"table_name":"可选表名","rows":[ {...} ]}
 */
@Service("DedupDataSaveComponent")
@BixComponentPackage(dirname = "hkbdst/dedup", type = "SYSTEM")
public class DedupDataSaveComponent extends ABaseComponent {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired
    private DedupJsonTableService dedupJsonTableService;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "DedupDataSaveComponent", memo = "保存大模型清洗后的数据", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "table_name", comment = "目标表名，可选，为空自动生成"),
        @ParamItem(type = "java.util.List", name = "rows", comment = "清洗后的JSON数据数组")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "保存结果，含 clean_table / row_count")
    })
    public Object run(Map param) {
        String tableName = param == null || param.get("table_name") == null
                ? "" : param.get("table_name").toString();
        Object rowsObj = param == null ? null : param.get("rows");
        List<JsonNode> records = new ArrayList<>();
        if (rowsObj instanceof List<?> list) {
            for (Object item : list) {
                records.add(MAPPER.valueToTree(item));
            }
        }
        if (records.isEmpty()) {
            throw new RuntimeException("参数 rows 不能为空");
        }
        return dedupJsonTableService.writeRecords(tableName, records);
    }
}
