package com.sunsheen.hearken.hkbdst.catalog.component;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * DW 库表清单构件：自定义 API 编辑页选择「DW」数据源时，直接查系统内置 DW 库
 * （application*.yml 中 hearken.database.hkbdstdw 数据源），不走资料集注册表。
 *
 * <p>不传 table_name 返回表名+表备注；传 table_name 返回该表的字段+字段备注。
 * 复用现有数据浏览数据映射：selectTargetAll.dm8 / selectTableColumns.dm8（达梦口径，owner 取登录用户名大写）。
 */
@Service("DwTableListComponent")
@BixComponentPackage(dirname = "hkbdst/catalog", type = "SYSTEM")
public class DwTableListComponent extends ABaseComponent {

    /** DW 库对应的持久化单元名（application*.yml 中 hearken.database 下的数据源名） */
    @Value("${hearken.gather.dw.persistence-unit:hkbdstdw}")
    private String dwPersistenceUnit;

    /** DW 库 owner / schema，达梦取登录用户名大写 */
    @Value("${hearken.gather.dw.schema:HKBDST_DW}")
    private String dwSchema;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "DwTableListComponent", memo = "查询 DW 库表清单/表字段（含备注）", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "table_name", comment = "表名，可空；空则返回表清单，非空则返回该表字段清单")
    })
    @Returns({@ReturnItem(type = "java.util.List", name = "result", comment = "表清单或字段清单")})
    public Object run(Map param) {
        String tableName = param.get("table_name") == null ? "" : param.get("table_name").toString().trim();
        Map<String, Object> query = new HashMap<>();
        query.put("persistenceUnit", dwPersistenceUnit);
        if (tableName.isEmpty()) {
            // 表清单：表名 + 表备注
            query.put("dbSchema", dwSchema);
            query.put("dataId", "selectTargetAll.dm8");
        } else {
            // 表字段：字段名 + 类型 + 长度 + 精度 + 字段备注
            query.put("owner", dwSchema);
            query.put("tableName", tableName);
            query.put("dataId", "selectTableColumns.dm8");
        }
        return queryDataForList.run(query);
    }
}
