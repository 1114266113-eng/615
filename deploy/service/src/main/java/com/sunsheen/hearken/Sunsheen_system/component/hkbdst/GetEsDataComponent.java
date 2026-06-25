package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import io.micrometer.common.util.StringUtils;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.*;

@Service("GetEsDataComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class GetEsDataComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "GetEsDataComponent", memo = "获取es的数据",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        String connectId = MapUtils.getString(param, "connectId");
        try {
            if (StringUtils.isBlank(connectId)) {
                throw new RuntimeException("连接id不能为空");
            }

            // 分页参数
            int pageNum = MapUtils.getInteger(param, "pageNum", 1);
            int pageSize = MapUtils.getInteger(param, "pageSize", 10);
            int from = (pageNum - 1) * pageSize;

            // 获取连接配置
            param.put("dataId", "StructuredGather.selectConfigById");
            List<Map> run = (List<Map>) queryData.run(param);
            if (CollectionUtils.isEmpty(run)) {
                throw new RuntimeException("未找到对应的连接配置，connectId:" + connectId);
            }
            Map<String, Object> connectInfo = run.get(0);
            Map config = new HashMap();
            config.put("username", MapUtils.getString(connectInfo, "db_username"));
            config.put("password", MapUtils.getString(connectInfo, "db_password"));
            ServiceContexts.getDataSourceAdapter("elasticsearch").addDataSource(connectId, config);

            // 执行ES查询（DSL中已包含from/size）
            param.put("dataId", "selectEsData.esSelectByDsl");
            param.put("persistenceUnit", connectId);
            List<Map> esResult = (List<Map>) queryData.run(param);

            ServiceContexts.getDataSourceAdapter("elasticsearch").deleteDataSource(connectId);

            // 转换返回格式
            return buildResult(esResult, pageNum, pageSize);

        } catch (Exception e) {
            ServiceContexts.getDataSourceAdapter("elasticsearch").deleteDataSource(connectId);
            throw new RuntimeException(e);
        }
    }

    private Map<String, Object> buildResult(List<Map> esResult, int pageNum, int pageSize) {
        Map<String, Object> result = new LinkedHashMap<>();

        if (CollectionUtils.isEmpty(esResult)) {
            result.put("columns", new ArrayList<>());
            result.put("data", new ArrayList<>());
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
            result.put("totalCount", 0);
            result.put("totalPages", 0);
            result.put("success", true);
            return result;
        }

        Set<String> fieldSet = new LinkedHashSet<>();
        for (Map<String, Object> hit : esResult) {
            if (hit != null) {
                fieldSet.addAll(hit.keySet());
            }
        }

        List<Map<String, String>> columns = new ArrayList<>();
        for (String fieldName : fieldSet) {
            Map<String, String> col = new LinkedHashMap<>();
            col.put("fieldName", fieldName);
            columns.add(col);
        }

        long totalCount = esResult.size();
        result.put("columns", columns);
        result.put("data", esResult);  // 直接返回原列表
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        result.put("totalCount", totalCount);
        result.put("totalPages", (int) Math.ceil((double) totalCount / pageSize));
        result.put("success", true);
        return result;
    }

}