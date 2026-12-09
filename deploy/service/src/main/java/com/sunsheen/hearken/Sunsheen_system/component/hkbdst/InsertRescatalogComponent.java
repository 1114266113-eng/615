package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.IdUtil;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Service("InsertRescatalogComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class InsertRescatalogComponent extends ABaseComponent {
@Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Override
    @MultiTransactional
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "InsertRescatalogComponent", memo = "添加资源目录",type = "data")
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
        //资料集元数据表
        List<Map> metadata = (List<Map>) param.get("metaData");
        if (metadata != null && metadata.size() > 0) {
            for (Map item : metadata) {
                // Excel 导入的新字段：metadata_id 以 excel_new_ 开头，先新建 bdst_metadata 再关联
                Object mid = item.get("metadata_id");
                if (mid != null && mid.toString().startsWith("excel_new_")) {
                    String realId = IdUtil.getSnowflakeNextIdStr();
                    item.put("metadata_id", realId);
                    // 数据类型优先用 Excel 推断的
                    Object dt = item.get("excelDataType");
                    if (dt == null) dt = item.get("data_type");
                    Object dl = item.get("excelDataLength");
                    if (dl == null) dl = item.get("data_length");

                    Map<String, Object> metaRow = new HashMap<>();
                    metaRow.put("metadata_id", realId);
                    metaRow.put("metadata_code", item.get("metadata_code"));
                    // metadata_name 优先用 name，没有则用 code
                    Object name = item.get("metadata_name");
                    if (name == null || name.toString().isEmpty()) name = item.get("metadata_code");
                    metaRow.put("metadata_name", name);
                    metaRow.put("data_type", dt);
                    metaRow.put("data_length", dl);

                    Map<Object, Object> mExcel = new HashMap<>();
                    mExcel.put("dataId", "Rescatalog.insertExcelMetadata");
                    mExcel.put("data", metaRow);
                    saveData.run(mExcel);
                }
                item.put("rescatalog_record_id", rescatalog_record_id);
            }
        }
        Map<Object, Object> map1 = new HashMap<>();
        map1.put("dataId", "Rescatalog.insertRescatalogAndMetaData");
        map1.put("data", metadata);
        saveData.run(map1);
          //资料集表
        Map<Object, Object> map2 = new HashMap<>();
        map2.put("dataId", "Rescatalog.insertRescatalog");
        map2.put("data", param);
       return  saveData.run(map2);
    }
}
