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
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 非结构化数据采集构件
 */
@Service("FileInGatherDataComponent")
@BixComponentPackage(dirname = "hkbdst/filein", type = "SYSTEM")
public class FileInGatherDataComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote
    @Component(name = "FileInGatherDataComponent", memo = "获取非结构化数据", type = "data")
    @Params({
        @ParamItem(type = "String", name = "in_file_config_id", comment = "非结构化数据配置ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "非结构化数据")
    })
    public Object run(Map param) {
        String in_file_config_id = (String) param.get("in_file_config_id");
        if (in_file_config_id == null || in_file_config_id.trim().isEmpty()) {
            throw new RuntimeException("in_file_config_id不能为空");
        }
        
        Map map = new HashMap<>();
        map.put("in_file_config_id", in_file_config_id);
        map.put("dataId", "FileInGather.fileconfig");
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(map);
        if (resultList == null || resultList.isEmpty()) {
            throw new RuntimeException("未找到非结构化数据配置，in_file_config_id=" + in_file_config_id);
        }
        Map fileConfig = resultList.get(0);
        
        
        
        return "数据采集成功";
    }
}
