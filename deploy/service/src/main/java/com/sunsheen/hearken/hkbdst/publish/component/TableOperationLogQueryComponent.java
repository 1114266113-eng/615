package com.sunsheen.hearken.hkbdst.publish.component;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.hearken.hkbdst.publish.service.TableOperationLogService;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 表操作日志查询构件。
 *
 * <p>供「大数据资源管理系统 / 多维度建模版本管理 / 变更管理」页面展示对数据表的各类操作记录：
 * 创建表、新增字段、删除字段、创建版本快照、撤回发布等。
 */
@Service("TableOperationLogQueryComponent")
@BixComponentPackage(dirname = "hkbdst/publish", type = "SYSTEM")
public class TableOperationLogQueryComponent extends ABaseComponent {

    @Autowired
    private TableOperationLogService tableOperationLogService;

    @Override
    @WebRemote(paramsType = {"json"})
    @Component(name = "TableOperationLogQueryComponent", memo = "表操作日志查询", type = "data")
    @Params({
        @ParamItem(type = "String", name = "table_code", comment = "表编码/表名，可选，支持模糊匹配"),
        @ParamItem(type = "String", name = "operation_type", comment = "操作类型，可选")
    })
    @Returns({
        @ReturnItem(type = "java.util.List", name = "result", comment = "操作日志列表")
    })
    public Object run(Map param) {
        Object tableCode = param == null ? null : param.get("table_code");
        Object operationType = param == null ? null : param.get("operation_type");
        List<Map<String, Object>> logs = tableOperationLogService.listLogs(
                tableCode == null || String.valueOf(tableCode).trim().isEmpty() ? null : tableCode.toString(),
                operationType == null || String.valueOf(operationType).trim().isEmpty() ? null : operationType.toString());
        return logs;
    }
}
