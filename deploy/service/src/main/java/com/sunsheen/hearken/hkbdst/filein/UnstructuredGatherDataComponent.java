package com.sunsheen.hearken.hkbdst.filein;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseDialect;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 非结构化资料集采集构件
 */
@Service("UnstructuredGatherDataComponent")
@BixComponentPackage(dirname = "hkbdst/filein", type = "SYSTEM")
public class UnstructuredGatherDataComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote
    @Component(name = "UnstructuredGatherDataComponent", memo = "获取非结构化资料集数据", type = "data")
    @Params({
        @ParamItem(type = "String", name = "in_db_config_id", comment = "非结构化资料集记录ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "非结构化资料集数据")
    })
    public Object run(Map param) {
        String in_db_config_id = (String) param.get("in_db_config_id");
        if (in_db_config_id == null || in_db_config_id.trim().isEmpty()) {
            throw new RuntimeException("in_db_config_id不能为空");
        }

        Map map = new HashMap<>();
        map.put("in_db_config_id", in_db_config_id);
        map.put("dataId", "StructuredGather.dbconfig");
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(map);
        if (resultList == null || resultList.isEmpty()) {
            throw new RuntimeException("未找到资料集配置，in_db_config_id=" + in_db_config_id);
        }
        Map tableConfig = resultList.get(0);

        
        
        
        return "数据采集成功";
    }

    
}
