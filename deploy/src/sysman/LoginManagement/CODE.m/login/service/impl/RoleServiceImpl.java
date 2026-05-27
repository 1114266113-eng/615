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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.Role;
import com.sunsheen.hearken.Sunsheen_system.login.service.RoleService;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl  implements RoleService {
	
	@Autowired
    @Qualifier("QueryDataForListComponent")
	IDataPort qDataForList;
	
	@Override
	public List<Role> listByUserId(Object userId) {
	  List<Role> roles = 	new ArrayList<Role>();
	  
	  Map<String,String> param = new HashMap<>();
      param.put("dataId", "ADP_Role.selectByUserId");
      param.put("user_id", userId.toString());
      @SuppressWarnings("unchecked")
	  List<Map<String,Object>> dataList = (List<Map<String,Object>>) qDataForList.run(param);
	      
	     
	  if(dataList!=null && !dataList.isEmpty()) {
		  
		  for(Map<String,Object> data : dataList) {
			  Role role = new Role();
			  role.setRoleId(data.get("role_id").toString());
			  role.setRoleCode(data.get("role_code").toString());
			  role.setRoleName(data.get("role_name").toString());
			  roles.add(role);
		  }
		  
		  
	  }
		  
		
	  return  roles;//this.baseMapper.listByUserId(userId);
	}

	@Override
	public List<Role> list() {
		  List<Role> roles = 	new ArrayList<Role>();
		  
		  Map<String,String> param = new HashMap<>();
	      param.put("dataId", "ADP_Role.selectAll");
	      @SuppressWarnings("unchecked")
		  List<Map<String,Object>> dataList = (List<Map<String,Object>>) qDataForList.run(param);
		      
		     
		  if(dataList!=null && !dataList.isEmpty()) {
			  for(Map<String,Object> data : dataList) {
				  Role role = new Role();
				  Object role_id = data.get("role_id");
				  if(role_id!=null) {
					  role.setRoleId(role_id.toString());
				  }
				  role.setRoleCode(data.get("role_code").toString());
				  role.setRoleName(data.get("role_name").toString());
				  if(!roles.contains(role)) {
					  roles.add(role);
				  }
			  }
		  }
			  
			
		  return  roles;//this.baseMapper.listByUserId(userId);
	}

	@Override
	public List<Role> listByResourceId(String id) {
		  List<Role> roles = 	new ArrayList<Role>();
		  
		  Map<String,String> param = new HashMap<>();
	      param.put("dataId", "ADP_Role.selectByResourceId");
	      param.put("resourceId", id);
	      @SuppressWarnings("unchecked")
		  List<Map<String,Object>> dataList = (List<Map<String,Object>>) qDataForList.run(param);
		      
		  if(dataList!=null && !dataList.isEmpty()) {
			  
			  for(Map<String,Object> data : dataList) {
				  Role role = new Role();
				  role.setRoleCode(data.get("role_code").toString());
				  roles.add(role);
			  }
			  
		  }
			  
			
		  return  roles;
	}
}
