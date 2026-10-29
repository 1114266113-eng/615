package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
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

import cn.dev33.satoken.stp.StpUtil;
import lombok.extern.slf4j.Slf4j;

/**
 * 按当前登录人查询可查看的数据表（数据源连接）。
 *
 * <p>前端调用：{@code GET /data/SelectVisibleConnect.json}（可选 connect_name 过滤）
 * <p>登录人从 sa-token 取 user_id，关联 db_config_connect_user 权限表，返回其可查看的连接清单。
 */
@Slf4j
@Service("SelectVisibleConnectComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class SelectVisibleConnectComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "SelectVisibleConnectComponent", memo = "按当前登录人获取可查看的数据表(数据源连接)", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "connect_name", comment = "可选，按连接名称模糊过滤")
    })
    @Returns({@ReturnItem(type = "java.util.List", name = "result", comment = "当前登录人可查看的数据源连接列表")})
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Object run(Map param) {
        String userId;
        try {
            userId = StpUtil.getLoginIdAsString();
        } catch (Exception e) {
            throw new RuntimeException("未获取到当前登录用户，请先登录", e);
        }

        Map<String, Object> query = new HashMap<>();
        query.put("dataId", "DbConnect.selectVisibleConnect");
        query.put("user_id", userId);
        String connectName = str(param.get("connect_name"));
        if (!connectName.isEmpty()) {
            query.put("connect_name", connectName);
        }
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryData.run(query);
        log.info("当前登录人 {} 可查看数据表 {} 个", userId, list == null ? 0 : list.size());
        return list;
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
