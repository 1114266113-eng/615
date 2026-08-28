package com.sunsheen.hearken.bdst.external.api;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 非结构化数据表结构构件
 * 返回 bdst_rescatalog_file 表的固定结构（字段英文名、中文名、类型）。
 * 请求方式 POST /data/UnstructuredFileSchema.json
 * 返回: { columns: [ { fieldName, fieldComment, fieldType }, ... ] }
 */
@Service("UnstructuredFileSchemaComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class UnstructuredFileSchemaComponent extends ABaseComponent {

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "UnstructuredFileSchemaComponent", memo = "非结构化数据表结构", type = "data")
    @Params({})
    @Returns({
        @ReturnItem(type = "java.util.List", name = "columns", comment = "字段列表，每项含 fieldName/fieldComment/fieldType")
    })
    public Object run(Map param) {
        List<Map<String, Object>> columns = new ArrayList<>();
        columns.add(field("file_id", "文件id", "varchar(32)"));
        columns.add(field("in_file_config_id", "配置表id", "varchar(32)"));
        columns.add(field("rescatalog_id", "资料集ID", "varchar(32)"));
        columns.add(field("origin_file_name", "文本原名称", "varchar(255)"));
        columns.add(field("origin_file_path", "文本原路径", "varchar(255)"));
        columns.add(field("file_name", "文件名", "varchar(255)"));
        columns.add(field("file_path", "文件路径", "text"));
        columns.add(field("file_modifyTime", "文件时间，时间戳", "bigint(20)"));
        columns.add(field("file_download_url", "下载地址", "varchar(255)"));
        columns.add(field("file_size", "文件大小", "float(18,0)"));
        columns.add(field("file_type", "文件类型（扩展名）", "varchar(10)"));
        columns.add(field("memo", "文件描述", "text"));
        columns.add(field("created_user_id", "创建人ID", "varchar(32)"));
        columns.add(field("created_user_name", "创建人姓名", "varchar(32)"));
        columns.add(field("creation_date", "创建日期", "timestamp"));
        columns.add(field("last_updated_user_id", "修改人ID", "varchar(32)"));
        columns.add(field("last_updated_user_name", "修改人姓名", "varchar(32)"));
        columns.add(field("last_updated_date", "修改时间", "timestamp"));
        columns.add(field("last_updated_ip", "数据最后更新IP地址", "varchar(32)"));
        columns.add(field("storage_id", "存储方式id", "varchar(32)"));
        columns.add(field("duration_time", "耗时，毫秒", "float"));

        Map<String, Object> result = new HashMap<>();
        result.put("columns", columns);
        return result;
    }

    private static Map<String, Object> field(String fieldName, String fieldComment, String fieldType) {
        Map<String, Object> m = new HashMap<>();
        m.put("fieldName", fieldName);
        m.put("fieldComment", fieldComment);
        m.put("fieldType", fieldType);
        return m;
    }
}
