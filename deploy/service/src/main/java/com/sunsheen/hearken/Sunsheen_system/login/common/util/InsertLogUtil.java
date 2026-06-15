package com.sunsheen.hearken.Sunsheen_system.login.common.util;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import com.alibaba.druid.util.StringUtils;
import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.User;
import com.sunsheen.hearken.Sunsheen_system.login.service.UserService;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.http.HttpServletRequest;
@Component
public class InsertLogUtil {
 @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;
      @Autowired
  @Qualifier("SaveDataComponent")
  private IDataPort saveData;
  @Autowired
  private UserService userService;
         /**
   * 保存登录日志
   *
   * @param params 日志参数
   * @param content 日志内容
   */
  public void saveLoginLog(Map<String, Object> params, String content) {
    params.put("content", content);
    Map<String, Object> result = new HashMap<>();
    result.put("data", params);
    result.put("dataId", "Log.saveRecord");
    saveData.run(result);
  }
    public Map<String, Object> buildLoginLogParams(String userName,Integer logType) {
      Map<String, Object> data = new HashMap<>();
      data.put("account", userName);
      data.put("dataId", "userManagement.selectUser");
      List<Map<String, Object>> userList =(List<Map<String, Object>>) queryData.run(data);
      String unit="默认单位";
      if (CollectionUtils.isNotEmpty(userList)) {
        unit=(String) userList.get(0).get("department_name");
      } 
    if (StringUtils.isEmpty(userName)) {
      String userId = StpUtil.getLoginIdAsString();
      User user = userService.getById(userId);
      userName=user.getAccount();
    }  
    Map<String, Object> params = new HashMap<>();
    params.put("account", userName);
    params.put("user_name", userName);
    params.put("createtime", new Date());
    params.put("ip", getClientIp());
    params.put("unit", unit);
    params.put("log_type", logType);
    return params;
  }
/**
   * 获取客户端IP地址
   */
  private String getClientIp() {
    HttpServletRequest request = (HttpServletRequest) SaHolder.getRequest().getSource();
    if (request == null) {
      return "unknown";
    }

    String ip = request.getHeader("X-Forwarded-For");
    if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
      ip = request.getHeader("Proxy-Client-IP");
    }
    if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
      ip = request.getHeader("WL-Proxy-Client-IP");
    }
    if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
      ip = request.getHeader("HTTP_CLIENT_IP");
    }
    if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
      ip = request.getHeader("HTTP_X_FORWARDED_FOR");
    }
    if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
      ip = request.getRemoteAddr();
    }

    // 处理多个IP的情况，取第一个
    if (ip != null && ip.contains(",")) {
      ip = ip.split(",")[0].trim();
    }

    return ip;
  }
}
