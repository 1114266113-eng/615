package com.sunsheen.hearken.hkbdst.api;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
 * 数据 API 接口一次性保存构件。
 *
 * <p>对外暴露 {@code POST /data/ApiSave.json}，一个事务内完成：
 * 主表 {@code bdst_api_interface} 新增/更新 + 子表（{@code bdst_api_field /
 * bdst_api_condition / bdst_api_ip}）先删后批量插。
 *
 * <p>替代前端串行 N 次 {@code /data/SaveData.json} 调用，保证原子性与性能。
 * 子表写入复用已有 dataId：ApiInterface.insertApi / updateApi / deleteXxxByApiId /
 * insertField / insertCondition / insertIp。
 */
@Slf4j
@Service("ApiSaveComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class ApiSaveComponent extends ABaseComponent {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    @Qualifier("SaveDataComponent")
    private IDataPort saveData;

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "ApiSaveComponent", memo = "数据API接口一次性保存(主表+字段+条件+IP)", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "mode", comment = "add 新增 / edit 更新；空时按 api_id 是否存在判断"),
            @ParamItem(type = "java.lang.String", name = "api_id", comment = "接口ID；add 时为空由后端生成 API_<雪花>"),
            @ParamItem(type = "java.util.Map", name = "main", comment = "主表字段：api_name/data_layer/table_code/table_remark/api_url/http_method/output_format/content_type/async_flag/page_flag/compress_flag/publish_state"),
            @ParamItem(type = "java.util.List", name = "fields", comment = "输出字段列表，每项 {field_name,field_alias,field_type,field_desc,field_seq}"),
            @ParamItem(type = "java.util.List", name = "conditions", comment = "条件列表，每项 {condition_id,parent_id,node_kind,logic,field_name,operator,condition_value,connector,condition_seq}"),
            @ParamItem(type = "java.util.List", name = "ips", comment = "IP白名单字符串列表")
    })
    @Returns({@ReturnItem(type = "java.util.Map", name = "result", comment = "{api_id}")})
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Object run(Map param) {
        String mode = str(param.get("mode"));
        String apiId = str(param.get("api_id"));
        Map<String, Object> main = (Map<String, Object>) param.get("main");
        if (main == null) {
            main = new LinkedHashMap<>();
        }
        List<Map<String, Object>> fields = (List<Map<String, Object>>) param.get("fields");
        if (fields == null) {
            fields = new ArrayList<>();
        }
        List<Map<String, Object>> conditions = (List<Map<String, Object>>) param.get("conditions");
        if (conditions == null) {
            conditions = new ArrayList<>();
        }
        List<String> ips = (List<String>) param.get("ips");
        if (ips == null) {
            ips = new ArrayList<>();
        }

        boolean isAdd = "add".equalsIgnoreCase(mode) || apiId.isEmpty();
        if (isAdd && apiId.isEmpty()) {
            apiId = "API_" + IdUtil.getSnowflakeNextIdStr();
        }
        String now = LocalDateTime.now().format(TS);

        // 1. 主表新增/更新
        if (isAdd) {
            main.put("api_id", apiId);
            main.put("creation_date", now);
            main.put("last_updated_date", now);
            save(main, "ApiInterface.insertApi");
            log.info("新增接口主表 api_id={}", apiId);
        } else {
            main.put("api_id", apiId);
            main.put("last_updated_date", now);
            save(main, "ApiInterface.updateApi");
            log.info("更新接口主表 api_id={}", apiId);
        }

        // 2. 字段：先删后插
        deleteByApiId(apiId, "ApiInterface.deleteFieldsByApiId");
        int fseq = 0;
        for (Map<String, Object> f : fields) {
            f.put("field_id", "FD_" + apiId + "_" + fseq);
            f.put("api_id", apiId);
            if (f.get("field_seq") == null) {
                f.put("field_seq", fseq);
            }
            save(f, "ApiInterface.insertField");
            fseq++;
        }

        // 3. 条件：先删后插
        deleteByApiId(apiId, "ApiInterface.deleteConditionsByApiId");
        int cseq = 0;
        for (Map<String, Object> c : conditions) {
            if (str(c.get("condition_id")).isEmpty()) {
                c.put("condition_id", "CD_" + apiId + "_" + cseq);
            }
            c.put("api_id", apiId);
            if (c.get("condition_seq") == null) {
                c.put("condition_seq", cseq);
            }
            save(c, "ApiInterface.insertCondition");
            cseq++;
        }

        // 4. IP 白名单：先删后插
        deleteByApiId(apiId, "ApiInterface.deleteIpsByApiId");
        int iseq = 0;
        for (String ip : ips) {
            if (ip == null || ip.trim().isEmpty()) {
                continue;
            }
            Map<String, Object> ipData = new LinkedHashMap<>();
            ipData.put("ip_id", "IP_" + apiId + "_" + iseq);
            ipData.put("api_id", apiId);
            ipData.put("ip_value", ip.trim());
            ipData.put("creation_date", now);
            save(ipData, "ApiInterface.insertIp");
            iseq++;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("api_id", apiId);
        result.put("field_count", fseq);
        result.put("condition_count", cseq);
        result.put("ip_count", iseq);
        result.put("msg", "保存成功");
        return result;
    }

    /** 单行保存：data 为 Map，走 SaveDataComponent 执行 dataId 对应 SQL */
    private void save(Map<String, Object> data, String dataId) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("dataId", dataId);
        p.put("data", data);
        saveData.run(p);
    }

    /** 按 api_id 删除子表全部行 */
    private void deleteByApiId(String apiId, String dataId) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("api_id", apiId);
        save(data, dataId);
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString().trim();
    }
}
