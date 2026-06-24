package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import cn.hutool.core.util.IdUtil;
import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Service("InsertUnStructureRescatalogComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class InsertUnStructureRescatalogComponent extends ABaseComponent {
@Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @MultiTransactional
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "InsertUnStructureRescatalogComponent", memo = "添加非结构资源集成",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})  
    public Object run(Map param) {
        String rescatalog_record_id = IdUtil.getSnowflakeNextIdStr();
        param.put("rescatalog_record_id", rescatalog_record_id);
        //资料集分类表
        List<Map> typeId = (List<Map>) param.get("typeId");
        if (typeId != null && typeId.size() > 0) {
            for (Map item : typeId) {
                item.put("rescatalog_record_id", rescatalog_record_id);
            }
        }
        Map<Object, Object> map = new HashMap<>();
        map.put("dataId", "Rescatalog.insertRescatalogAndType");
        map.put("data", typeId);
        saveData.run(map);
          //资料集表
        Map<Object, Object> map2 = new HashMap<>();
        map2.put("dataId", "UnstructuredDataSet.insetUnstructuredData");
        map2.put("data", param);
       return  saveData.run(map2);
    }
}