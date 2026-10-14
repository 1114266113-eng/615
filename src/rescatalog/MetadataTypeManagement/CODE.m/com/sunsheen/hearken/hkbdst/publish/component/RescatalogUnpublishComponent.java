package com.sunsheen.hearken.hkbdst.publish.component;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 资料集撤回构件：将已发布资料集状态改回未发布(00)，
 * 并清除发布视图表 bdst_rescatalog 中的记录，保证重新发布时可重新写入。
 */
@Service("RescatalogUnpublishComponent")
@BixComponentPackage(dirname = "hkbdst/publish", type = "SYSTEM")
public class RescatalogUnpublishComponent extends ABaseComponent {

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @WebRemote
    @Component(name = "RescatalogUnpublishComponent", memo = "资料集撤回：状态改回未发布并清除发布视图记录", type = "data")
    @Params({
        @ParamItem(type = "String", name = "rescatalog_record_id", comment = "资料集记录ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "撤回结果")
    })
    @Transactional
    public Object run(Map param) {
        String rescatalogRecordId = (String) param.get("rescatalog_record_id");
        if (rescatalogRecordId == null || rescatalogRecordId.isEmpty()) {
            throw new RuntimeException("rescatalog_record_id不能为空");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("rescatalog_record_id", rescatalogRecordId);
        Map<String, Object> saveParam = new HashMap<>();
        saveParam.put("data", data);
        // 状态改回未发布(00)
        saveParam.put("dataId", "RescatalogRecord.unpub");
        saveData.run(saveParam);
        // 清除发布视图表 bdst_rescatalog 记录，避免重新发布时主键冲突
        saveParam.put("dataId", "Rescatalog.deletePubRescatalog");
        saveData.run(saveParam);
        return "撤回成功";
    }
}
