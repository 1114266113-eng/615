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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.Sunsheen_system.login.common.constant.StatusEnum;
import com.sunsheen.hearken.Sunsheen_system.login.exception.NotFoundException;
import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.User;
import com.sunsheen.hearken.Sunsheen_system.login.service.UserService;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserServiceImpl  implements UserService {


  //private final UserRepository userRepository;
  //private final RoleRepository roleRepository;
  
  
  @Autowired
  @Qualifier("QueryDataForListComponent")
  IDataPort qDataForList;
  
  
  @Autowired
  @Qualifier("GridDataComponent")
  IDataPort gDataForList;
  
  @Autowired
  @Qualifier("SaveDataComponent")
  IDataPort sData;
  


  @Override
  public User getById(String userId) {
	  Map<String,String> param = new HashMap<>();
      param.put("dataId", "ADP_User.selectById");
      param.put("id", userId);
      @SuppressWarnings("unchecked")
	  List<Map<String,Object>> dataList = (List<Map<String,Object>>) qDataForList.run(param);
      
      User user = buildUser(true, dataList);
     
      return user;
  }

  @Override
  public User getByAccount(String account) {
	  Map<String,String> param = new HashMap<>();
      param.put("dataId", "ADP_User.selectByAccount");
      param.put("account", account);
    //   @SuppressWarnings("unchecked")
	  List<Map<String,Object>> dataList = (List<Map<String,Object>>) qDataForList.run(param);
      User user =new User();
      if(dataList.size()>0) {
           user = buildUser(true, dataList);
      }
      return user;
  }
  @Override
  public User  getCurrentUser() {
	  Map<String,String> param = new HashMap<>();
      param.put("dataId", "ADP_User.getCurrtentUser");
      @SuppressWarnings("unchecked")
	  List<Map<String,Object>> dataList = (List<Map<String,Object>>) qDataForList.run(param);

      User user = buildUser(true, dataList);
      return user;
  }
  
 

  private User buildUser( boolean isCheck, List<Map<String, Object>> dataList) {
	  if(dataList.size()==0) {
    	  if(isCheck) {
    		  throw new NotFoundException("用户不存在或未入网!");
    	  }
    	  return null;
      }
      
      User user = new User();
      Map<String,Object>  userMap = dataList.get(0);

      Object user_idObj = userMap.get("id");
      if(user_idObj!=null) {
    	  String user_id = user_idObj.toString();
    	  user.setId(user_id);
      }
      Object is_network = userMap.get("is_network");
      if(is_network!=null) {
          Integer network = (Integer) is_network;
          user.setIs_network(network);
      }
      Object accountObj  = userMap.get("account");
      if(accountObj!=null) {
    	  String account = accountObj.toString();
    	  user.setAccount(account);
          if (accountObj.equals("admin")) {
              user.setIsSuperAdmin(true);
          }
      }
      
      Object passwordObj = userMap.get("password");
      if(passwordObj!=null) {
    	  String password = passwordObj.toString();
    	  user.setPassword(password);
      }
        Object departmentId = userMap.get("department_id");
      if(departmentId!=null) {
    	  user.setDepartmentId(departmentId.toString());
      }
      Object departmentNameObj = userMap.get("department_name");
      if(departmentNameObj!=null) {
    	  user.setDepartmentName(departmentNameObj.toString());
      }
      Object nameObj = userMap.get("name");
      if(nameObj!=null) {
    	  user.setName(nameObj.toString());
      }
      Object statusObj = userMap.get("status");
      if(statusObj!=null) {
    	  user.setUserStatus(Integer.valueOf(statusObj.toString()).equals(StatusEnum.ENABLED.getValue())?StatusEnum.ENABLED:StatusEnum.DISABLED);
      }
      
      Object is_super_admin_Obj = userMap.get("is_super_admin");
      if(is_super_admin_Obj!=null) {
    	  String is_super_admin = is_super_admin_Obj.toString();
    	  user.setIsSuperAdmin(Boolean.valueOf(is_super_admin));
      }else {
    	  user.setIsSuperAdmin(false);
      }
	  return user;
  }

  @Override
  public Map<String, Object> getExtInfoByAccount(String account) {
	  Map<String,String> param = new HashMap<>();
      param.put("dataId", "ADP_User.extInfoByAccount");
      param.put("account", account);
      @SuppressWarnings("unchecked")
	  List<Map<String,Object>> dataList = (List<Map<String,Object>>) qDataForList.run(param);
      if(dataList.size()==0) {
    	  return new HashMap<String, Object>();
      }
      
      return dataList.get(0);
      
  }

  @Override
  public Map<String, Object> getExtInfoById(String id) {
	  Map<String,String> param = new HashMap<>();
      param.put("dataId", "ADP_User.extInfoById");
      param.put("id", id);
      @SuppressWarnings("unchecked")
	  List<Map<String,Object>> dataList = (List<Map<String,Object>>) qDataForList.run(param);
      if(dataList.size()==0) {
    	  return new HashMap<String, Object>();
      }
      
      return dataList.get(0);
  }



}
