package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.api.bean.SysUser;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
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
 * 按当前登录人查询已授予的数据库查看（人员数据库权限表）。
 *
 * <p>前端调用：{@code GET /data/SelectGrantedDbView.json}（可选 connect_name 过滤）
 * <p>登录人通过登录组件适配器取 account（兼容 CAS / sa-token 两种登录模式），
 * 关联 db_config_connect_user 权限表，返回该人员已授予查看权限的数据库连接清单（含授予人、授予时间）。
 */
@Slf4j
@Service("SelectGrantedDbViewComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class SelectGrantedDbViewComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "SelectGrantedDbViewComponent", memo = "按当前登录人查询已授予的数据库查看", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "connect_name", comment = "可选，按数据库连接名称模糊过滤")
    })
    @Returns({@ReturnItem(type = "java.util.List", name = "result", comment = "当前登录人已授予查看权限的数据库清单")})
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Object run(Map param) {
        String account = currentAccount();
        if (account.isEmpty()) {
            throw new RuntimeException("未获取到当前登录用户，请先登录");
        }

        Map<String, Object> query = new HashMap<>();
        query.put("dataId", "DbConnect.selectGrantedDbView");
        query.put("account", account);
        String connectName = str(param.get("connect_name"));
        if (!connectName.isEmpty()) {
            query.put("connect_name", connectName);
        }
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryData.run(query);
        log.info("当前登录人 {} 已授予数据库查看 {} 个", account, list == null ? 0 : list.size());
        return list;
    }

    /** 当前登录人账号：走登录组件适配器，CAS / sa-token 两种模式都能取到 */
    private String currentAccount() {
        try {
            SysUser user = ServiceContexts.getSystemAdapter().getCurrentUser();
            return user == null ? "" : str(user.getAccount());
        } catch (Exception e) {
            log.warn("获取当前登录用户失败", e);
            return "";
        }
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
