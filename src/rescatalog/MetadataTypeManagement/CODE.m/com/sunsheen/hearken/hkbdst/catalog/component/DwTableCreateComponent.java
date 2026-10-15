package com.sunsheen.hearken.hkbdst.catalog.component;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseDialect;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseUtil;
import com.sunsheen.hearken.hkbdst.dataimport.util.DataImportTargetResolver;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import lombok.extern.slf4j.Slf4j;

/**
 * DW 建表构件：把选中的 ODS 表字段按用户调整后的字段清单，在系统内置 DW 库中建立物理表。
 *
 * <p>建表前先校验 DW 库中是否已存在同名表：存在则直接抛错中止，不做任何改动（前端提示后保留填写内容）。
 * 列定义完全按前端传入的字段清单生成，不额外追加主键等平台保留列。
 */
@Slf4j
@Service("DwTableCreateComponent")
@BixComponentPackage(dirname = "hkbdst/catalog", type = "SYSTEM")
public class DwTableCreateComponent extends ABaseComponent {

    @Autowired
    private DataImportTargetResolver targetResolver;

    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "DwTableCreateComponent", memo = "在系统内置 DW 库中建表（先校验同名表）", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "table_code", comment = "表英文名（物理表名）"),
            @ParamItem(type = "java.lang.String", name = "table_name", comment = "表注释，写入表注释"),
            @ParamItem(type = "java.util.List", name = "fields", comment = "字段清单：field_name/field_comment/data_type/data_length/nullable")
    })
    @Returns({@ReturnItem(type = "java.util.Map", name = "result", comment = "建表结果")})
    public Object run(Map param) {
        String tableCode = str(param.get("table_code"));
        String tableName = str(param.get("table_name"));
        List<Map<String, Object>> fields = param.get("fields") instanceof List
                ? (List<Map<String, Object>>) param.get("fields") : null;

        if (tableCode.isEmpty()) {
            throw new RuntimeException("表英文名不能为空");
        }
        if (fields == null || fields.isEmpty()) {
            throw new RuntimeException("字段列表不能为空");
        }

        DataImportTargetResolver.Target target = targetResolver.resolveDwRequired();
        DatabaseType dbType = target.getDatabaseType();

        try (Connection connection = target.getDataSource().getConnection()) {
            // 建表前校验：DW 库已存在同名表则报错中止，不建表、不改动任何已有内容
            if (DatabaseUtil.getTableDetail(connection, dbType, target.getUsername(), tableCode) != null) {
                throw new RuntimeException("DW 库中已存在同名表[" + tableCode + "]，请修改表英文名后重试");
            }

            List<String> sqls = buildCreateTableSqls(tableCode, tableName, fields, dbType);
            DatabaseUtil.executeBatch(connection, sqls);
            log.info("DW 建表成功：table={}，字段数={}", tableCode, fields.size());
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("建表失败：" + e.getMessage(), e);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("table_code", tableCode);
        result.put("field_count", fields.size());
        result.put("msg", "建表成功：" + tableCode);
        return result;
    }

    /**
     * 生成建表与注释 SQL。
     *
     * <p>列类型复用 {@link DatabaseDialect#convertDataType}（达梦走 Oracle 口径），
     * 这样与平台其他建表逻辑的类型映射保持一致；是否可空按前端传入的 nullable 决定。
     */
    private List<String> buildCreateTableSqls(String tableCode, String tableName,
                                              List<Map<String, Object>> fields, DatabaseType dbType) {
        List<String> sqls = new ArrayList<>();
        StringBuilder create = new StringBuilder("CREATE TABLE ")
                .append(DatabaseUtil.quoteIdentifier(tableCode, dbType)).append(" (\n");

        List<String> comments = new ArrayList<>();
        for (int i = 0; i < fields.size(); i++) {
            Map<String, Object> field = fields.get(i);
            String columnName = str(field.get("field_name"));
            if (columnName.isEmpty()) {
                throw new RuntimeException("第 " + (i + 1) + " 个字段的字段名不能为空");
            }
            String columnType = DatabaseDialect.convertDataType(
                    str(field.get("data_type")), str(field.get("data_length")), dbType);
            boolean nullable = !"N".equalsIgnoreCase(str(field.get("nullable")));

            create.append("  ").append(DatabaseUtil.quoteIdentifier(columnName, dbType))
                    .append(" ").append(columnType);
            if (!nullable) {
                create.append(" NOT NULL");
            }
            create.append(i == fields.size() - 1 ? "\n" : ",\n");

            String comment = str(field.get("field_comment"));
            if (!comment.isEmpty()) {
                comments.add("COMMENT ON COLUMN " + DatabaseUtil.quoteIdentifier(tableCode, dbType)
                        + "." + DatabaseUtil.quoteIdentifier(columnName, dbType)
                        + " IS '" + comment.replace("'", "''") + "'");
            }
        }
        create.append(")");
        sqls.add(create.toString());

        if (!tableName.isEmpty()) {
            sqls.add("COMMENT ON TABLE " + DatabaseUtil.quoteIdentifier(tableCode, dbType)
                    + " IS '" + tableName.replace("'", "''") + "'");
        }
        sqls.addAll(comments);
        return sqls;
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
