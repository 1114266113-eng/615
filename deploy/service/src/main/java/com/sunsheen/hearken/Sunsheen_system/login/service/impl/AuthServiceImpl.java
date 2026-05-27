/*
 * Proprietary Software License
 *
 * Copyright (c) 2025 iboot
 *
 * This software and its associated documentation ("Software") are proprietary property of iboot.
 * Without explicit written permission from iboot, no individual or entity may:
 *
 * 1. Copy, modify, merge, publish, distribute, sublicense, or sell copies of the Software;
 * 2. Reverse engineer, decompile, or disassemble the Software;
 * 3. Remove or alter any copyright notices or other proprietary markings in the Software;
 * 4. Use the Software for any commercial purposes.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL
 * IBOOT BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN
 * ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION
 * WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 *
 * The Software may not be used without explicit written permission from iboot.
 * Author: tangsc.
 */

package com.sunsheen.hearken.Sunsheen_system.login.service.impl;

import java.util.ArrayList;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.sunsheen.hearken.Sunsheen_system.login.exception.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import com.alibaba.druid.util.StringUtils;
import com.sunsheen.hearken.Sunsheen_system.login.common.constant.StatusEnum;
import com.sunsheen.hearken.Sunsheen_system.login.common.enumdict.InheritanceSysUser;
import com.sunsheen.hearken.Sunsheen_system.login.common.util.InsertLogUtil;
import com.sunsheen.hearken.Sunsheen_system.login.common.util.MenuUtil;
import com.sunsheen.hearken.Sunsheen_system.login.common.util.UserUtil;
import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.Resource;
import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.User;
import com.sunsheen.hearken.Sunsheen_system.login.service.AuthService;
import com.sunsheen.hearken.Sunsheen_system.login.service.ResourceService;
import com.sunsheen.hearken.Sunsheen_system.login.service.UserService;
import com.sunsheen.hearken.Sunsheen_system.login.web.dto.LoginDTO;
import com.sunsheen.hearken.Sunsheen_system.login.web.vo.UserMenu;
import com.sunsheen.hearken.Sunsheen_system.login.web.vo.UserTokenInfo;
import com.sunsheen.hearken.dev.api.SystemAdapter;
import com.sunsheen.hearken.dev.api.bean.SysUser;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjectUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService , SystemAdapter {
  private final UserService userService;
  private final ResourceService resourceService;
  @Autowired
  @Qualifier("SaveDataComponent")
  private IDataPort saveData;
  @Autowired
  private  InsertLogUtil insertLogUtil;
  private  User user;

  @Override
  public UserTokenInfo login(LoginDTO loginDTO) {
     user = userService.getByAccount(loginDTO.getUserName());
    Map<String, Object> params = insertLogUtil.buildLoginLogParams(loginDTO.getUserName(),0);
  
    if (!ObjectUtil.isEmpty(user)) {
      if (StringUtils.isEmpty(user.getAccount())) {
        insertLogUtil.saveLoginLog(params, "用户不存在或密码错误：[" + loginDTO.getUserName() + "]");
      Assert.notNull(user.getAccount(), "用户不存在或密码错误");
    }
    if (StatusEnum.DISABLED.equals(user.getUserStatus())) {
      insertLogUtil.saveLoginLog(params, loginDTO.getUserName() + "用户已被禁用");
      Assert.isTrue(StatusEnum.ENABLED.equals(user.getUserStatus()), "用户被禁用");
    }
     if (user.getIs_network() == 0) {
       throw  new NotFoundException("用户未入网!");
     }
    }
    boolean isSame = UserUtil.checkIsSamePwd(loginDTO.getPassword(), user.getPassword());
    if (!isSame) {
      insertLogUtil.saveLoginLog(params, loginDTO.getUserName() + "用户密码错误");
      Assert.isTrue(isSame, "用户不存在或密码错误");
    }
    // 用户存在且密码匹配，生成token
    StpUtil.login(user.getId(), loginDTO.getRememberPassword());
    // 获取token并赋值
    SaTokenInfo saTokenInfo = StpUtil.getTokenInfo();
    UserTokenInfo userTokenInfo = new UserTokenInfo();
    userTokenInfo.setSaTokenInfo(saTokenInfo);
    insertLogUtil.saveLoginLog(params, loginDTO.getUserName() + "登录成功");
    return userTokenInfo;
  }
  @Override
  public List<UserMenu> getUserMenus(String userId) {
    List<Resource> resources = new ArrayList<Resource>();

    User user = userService.getById(userId);
    Assert.notNull(user, "用户不存在");

     if (user.getIsSuperAdmin()) {
       // 超级管理员返回所有菜单
       resources = resourceService.list();
       if (resources.size()==0) {
        throw new NotFoundException("用户未分配菜单");
       }
       return MenuUtil.generateUserMenus(resources);
     }

    // 获取用户所拥有的角色
    List<String> roleList = StpUtil.getRoleList(userId);
     List<Resource> resources1 = resourceService.getPermissionListByUserId(userId);
      // 根据角色获取角色所拥有的菜单
    resources = resourceService.listByRoleList(roleList);
    List<Resource> unionList = Stream.concat(resources1.stream(), resources.stream())
        .distinct() 
        .collect(Collectors.toList());
    if (unionList.size()==0) {
      throw new NotFoundException("用户未分配菜单");
    }
    return MenuUtil.generateUserMenus(unionList);
  }

  @Override
  public UserTokenInfo getUserInfo() {
    // 获取当前账户登录信息
    String userId = StpUtil.getLoginIdAsString();
    User user = userService.getById(userId);

    // 准备返回用户信息及token
    UserTokenInfo userTokenInfo = BeanUtil.toBean(user, UserTokenInfo.class);
    userTokenInfo.setRoles(StpUtil.getRoleList(userId));
    Map<String, Object> userExtInfoMap = userService.getExtInfoById(userId);
    userTokenInfo.setExtra(userExtInfoMap);

    HttpServletRequest httpServletRequest = (jakarta.servlet.http.HttpServletRequest) SaHolder.getRequest().getSource();
    if (httpServletRequest != null) {
      HttpSession session = httpServletRequest.getSession();
      session.setAttribute("$S", userTokenInfo.getExtra());
    }

    return userTokenInfo;
  }

  @Override
  public void logout1() {
    String loginId = StpUtil.getLoginIdAsString();
    StpUtil.logout(loginId);

    // 处理session中的数据
    HttpServletRequest httpServletRequest = (jakarta.servlet.http.HttpServletRequest) SaHolder.getRequest().getSource();
    if (httpServletRequest != null) {
      HttpSession session = httpServletRequest.getSession();
      if (session != null) {
        // 使 Session 失效
        session.invalidate();
      }
    }
  }

    @Override
  public boolean logout() {
      // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'logout'");
  }
  @Override
  public Boolean addUser(SysUser user) {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'addUser'");
  }
  @Override
  public Boolean deleteUser(String account) {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'deleteUser'");
  }
  @Override
  public boolean doLogin(String account, String password) {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'doLogin'");
  }
  @Override
  public boolean doLoginByAccount(String account) {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'doLoginByAccount'");
  }
  @Override
  public List<SysUser> getAllUsers() {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'getAllUsers'");
  }
  @Override
  public SysUser getCurrentUser() {
      InheritanceSysUser sysUser = new InheritanceSysUser();
        if(ObjectUtil.isNotEmpty(user)&&!StringUtils.isEmpty(user.getName())){
        sysUser.setAccount(user.getAccount());
        sysUser.setName(user.getName());
        sysUser.setId(user.getId());
        sysUser.setPassword(user.getPassword());
        sysUser.setDepartmentId(user.getDepartmentId());
        sysUser.setDepartmentName(user.getDepartmentName());
        sysUser.setIp(insertLogUtil.getClientIp());
        }
        return sysUser;
  }
  @Override
  public SysUser getUserByAccount(String account) {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'getUserByAccount'");
  }
  @Override
  public List<SysUser> getUserByName(String name) {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'getUserByName'");
  }
  @Override
  public List<SysUser> getUserLikeName(String name) {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'getUserLikeName'");
  }
  @Override
  public List<String> getUserRole() {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'getUserRole'");
  }
  @Override
  public List<String> getUserRoleByAccount(String account) {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'getUserRoleByAccount'");
  }
  @Override
  public boolean isAdministrator() {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'isAdministrator'");
  }
  @Override
  public boolean isLogined() {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'isLogined'");
  }
  @Override
  public Boolean password(String account, String oldPassword, String password) {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'password'");
  }
  @Override
  public Boolean resetPassword(String account, String password) {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'resetPassword'");
  }
  @Override
  public Boolean updateUser(SysUser user) {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'updateUser'");
  }



  
}