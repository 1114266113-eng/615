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

import cn.dev33.satoken.stp.StpUtil;
import com.sunsheen.hearken.Sunsheen_system.login.service.AuthService;
import com.sunsheen.hearken.dev.api.bean.SysUser;
import com.sunsheen.jfids.hearken.component.login.dto.ResourceDTO;
import com.sunsheen.jfids.hearken.component.login.dto.UserMenu;
import com.sunsheen.jfids.hearken.component.login.entity.Resource;
import com.sunsheen.jfids.hearken.component.login.entity.User;
import com.sunsheen.jfids.hearken.component.login.exception.NotFoundException;
import com.sunsheen.jfids.hearken.component.login.handler.SystemAdapterHandler;
import com.sunsheen.jfids.hearken.component.login.service.ResourceService;
import com.sunsheen.jfids.hearken.component.login.service.UserService;
import com.sunsheen.jfids.hearken.component.login.utils.InsertLogUtil;
import com.sunsheen.jfids.hearken.component.login.utils.MenuUtil;
import com.sunsheen.hearken.hkbdst.appcenter.service.UserMenuVisibilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
  private final UserService userService;
  private final ResourceService resourceService;

  @Autowired
  private InsertLogUtil insertLogUtil;
  @Autowired
  private SystemAdapterHandler systemAdapterHandler;
  @Autowired
  private UserMenuVisibilityService userMenuVisibilityService;

  @Override
  public List<UserMenu> getUserMenus() {
    List<ResourceDTO> resources = new ArrayList<ResourceDTO>();
    SysUser sysUser = systemAdapterHandler.getCurrentUser();
    Assert.notNull(sysUser, "用户不存在");

    //  if (user.getIsSuperAdmin()) {
    //    // 超级管理员返回所有菜单
    //    resources = resourceService.list();
    //    if (resources.size()==0) {
    //     throw new NotFoundException("用户未分配菜单");
    //    }
    //    return MenuUtil.generateUserMenus(resources);
    //  }

    // 获取用户所拥有的角色
    List<String> roleList = new ArrayList<>(systemAdapterHandler.getUserRole());
    //没有角色获取普通用户菜单
    if (roleList == null || roleList.size() == 0) {
      roleList.add("R_USER");
    }
    List<ResourceDTO> resources1 = systemAdapterHandler.getUserResourceByAccount(sysUser.getAccount());
    // 根据角色获取角色所拥有的菜单
    resources = systemAdapterHandler.listByRoleList(roleList);
    List<ResourceDTO> unionList = Stream.concat(resources1.stream(), resources.stream())
            .distinct()
            .collect(Collectors.toList());
    // 按账号过滤「页面显隐配置」中标记为隐藏的菜单（含其子菜单）
    unionList = userMenuVisibilityService.filterHidden(sysUser.getAccount(), unionList);
    if (unionList.size() == 0) {
      throw new NotFoundException("用户未分配菜单");
    }
    return MenuUtil.generateUserMenus(unionList);
  }
}