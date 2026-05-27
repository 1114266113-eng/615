package com.sunsheen.hearken.Sunsheen_system.login.common.util;

import java.util.Objects;

import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.User;
import com.sunsheen.hearken.Sunsheen_system.login.service.UserService;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.extra.spring.SpringUtil;

public class UserUtil {
  /**
   * 校验密码是否相同
   * @param sha256Hex SHA256 加密后的16进制字符串密码
   * @param pwdBCrypt BCrypt 加密后的密码
   * @return
   */
  public static boolean checkIsSamePwd(String sha256Hex, String pwdBCrypt) {
    return BCrypt.checkpw(sha256Hex, pwdBCrypt);
  }

  public static User getCurrentUser() {
    String loginId = StpUtil.getLoginIdAsString();
    if (Objects.isNull(loginId)) {
      // 返回系统管理员
      User user = new User();
      user.setId("1");
      user.setAccount("admin");
      user.setName("系统管理员");
      return user;
    }
    UserService userService = SpringUtil.getBean(UserService.class);
    return userService.getById(loginId);
  }
}
