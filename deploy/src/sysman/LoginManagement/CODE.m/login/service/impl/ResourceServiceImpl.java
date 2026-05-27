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

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.Resource;
import com.sunsheen.hearken.Sunsheen_system.login.service.ResourceService;
import com.sunsheen.hearken.Sunsheen_system.login.web.dto.ResourceDTO;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.IdUtil;
import lombok.extern.slf4j.Slf4j;
@Slf4j
@Service
public class ResourceServiceImpl implements ResourceService {
	  @Autowired
	  @Qualifier("QueryDataForListComponent")
    private IDataPort queryForList;
	  @Autowired
	  @Qualifier("SaveDataComponent")
    private IDataPort saveData;
	  @Autowired
	  @Qualifier("QueryDataForMapComponent")
    private IDataPort queryForMap;
	  @Autowired
	  @Qualifier( "QueryDataForObjectComponent")
    private IDataPort queryForObject;
	  @Autowired
	  @Qualifier("SaveDataComponent")
    private IDataPort deleteData;
	
  @Override
  public List<Resource> listByRoleList(List<String> roleList) {
    if (CollUtil.isEmpty(roleList)) {
      // 用户没有角色返回空集合权限码
      return new ArrayList<Resource>();
    }
    
    try {
        Map<String, Object> params = new HashMap<>();
        params.put("dataId", "ADP_Resource.listByRoleList");
        params.put("roles", roleList);
        @SuppressWarnings("unchecked")
		List<Map<String, Object>> list = (List<Map<String, Object>>) queryForList.run(params);
        return convertToResourceVOList(list);
    } catch (Exception e) {
        log.error("根据角色列表获取资源列表失败", e);
        throw new RuntimeException("根据角色列表获取资源列表失败：" + e.getMessage());
    }
    
    
    
     // return null;////this.baseMapper.listByRoleList(roleList);
  }

  @Override
  public List<Resource> list() {
	  try {
          Map<String, Object> params = new HashMap<>();
          params.put("dataId", "ADP_Resource.getResourceList");
          @SuppressWarnings("unchecked")
		  List<Map<String, Object>> list = (List<Map<String, Object>>) queryForList.run(params);
          return convertToResourceVOList(list);
      } catch (Exception e) {
          log.error("获取资源列表失败", e);
          throw new RuntimeException("获取资源列表失败：" + e.getMessage());
      }
  }
  


  public List<Resource> getResourceList(String parentId, Integer resourceType) {
      try {
          Map<String, Object> params = new HashMap<>();
          params.put("dataId", "ADP_Resource.getResourceList");
          Map<String, Object> data = new HashMap<>();
          if (parentId != null && !parentId.isEmpty()) {
              data.put("parentId", parentId);
          }
          if (resourceType != null) {
              data.put("resourceType", resourceType);
          }
          params.put("data", data);
          @SuppressWarnings("unchecked")
		  List<Map<String, Object>> list = (List<Map<String, Object>>) queryForList.run(params);
          return convertToResourceVOList(list);
      } catch (Exception e) {
          log.error("获取资源列表失败", e);
          throw new RuntimeException("获取资源列表失败：" + e.getMessage());
      }
  }

  public Resource getResourceById(String resourceId) {
      try {
          Map<String, Object> params = new HashMap<>();
          params.put("dataId", "ADP_Resource.getResourceById");
          Map<String, Object> data = new HashMap<>();
          data.put("resourceId", resourceId);
          params.put("data", data);
          @SuppressWarnings("unchecked")
		  Map<String, Object> result = (Map<String, Object>) queryForObject.run(params);
          return convertToResourceVO(result);
      } catch (Exception e) {
          log.error("获取资源详情失败，resourceId: {}", resourceId, e);
          throw new RuntimeException("获取资源详情失败：" + e.getMessage());
      }
  }
  @Transactional
  public void createResource(ResourceDTO resourceDTO) {
      try {
    	  resourceDTO.setResourceId(IdUtil.getSnowflakeNextIdStr());
          Map<String, Object> params = new HashMap<>();
          params.put("dataId", "ADP_Resource.createResource");
          Map<String, Object> data = convertToMap(resourceDTO);
          data.put("createTime", LocalDateTime.now());
          params.put("data", data);
          saveData.run(params);
          
          
          updateRoleResource(resourceDTO.getResourceId(),resourceDTO);
      } catch (Exception e) {
          log.error("创建资源失败", e);
          throw new RuntimeException("创建资源失败：" + e.getMessage());
      }
  }
  @Transactional
  public void updateResource(String resourceId, ResourceDTO resourceDTO) {
      try {
          Map<String, Object> params = new HashMap<>();
          params.put("dataId", "ADP_Resource.updateResource");
          Map<String, Object> data = convertToMap(resourceDTO);
          data.put("resourceId", resourceId);
          data.put("updateTime", LocalDateTime.now());
          params.put("data", data);
          saveData.run(params);
          
          updateRoleResource(resourceId,resourceDTO);
          
      } catch (Exception e) {
          log.error("更新资源失败，resourceId: {}", resourceId, e);
          throw new RuntimeException("更新资源失败：" + e.getMessage());
      }
  }
  
  /**
   * 新增角色资源关联关系
   * @param resourceId
   * @param resourceDTO
   */
  public void updateRoleResource(String resourceId, ResourceDTO resourceDTO) {
	  List<String> roles = resourceDTO.getRoles();
	  if(roles==null || roles.isEmpty()) {
		  return;
	  }
      try {
    	  //先删除资源对应的角色关联信息
    	  Map<String, Object> params1 = new HashMap<>();
		  params1.put("dataId", "ADP_Resource.deleteRoleResourcesByResourceId");
		  Map<String, Object> data1 =  new HashMap<>();
		  data1.put("resourceId", resourceId);
		  params1.put("data", data1);
		  saveData.run(params1);
    	  
		  //再批量新增数据。
		  List<Map<String, Object>> data = new ArrayList<Map<String,Object>>();
    	  for(String role : roles) {
    		  Map<String, Object> params = new HashMap<>();
    		  params.put("resourceId", resourceId);
    		  params.put("roleCode", role);
    		  params.put("id", IdUtil.getSnowflakeNextIdStr());
    		  data.add(params);
    	  }
    	  Map<String, Object> params = new HashMap<>();
    	  params.put("dataId", "ADP_Resource.insertRoleResources");
    	  params.put("data", data);
		  saveData.run(params);
    	  
      } catch (Exception e) {
          log.error("更新角色资源失败，resourceId: {}", resourceId, e);
          throw new RuntimeException("更新角色资源失败：" + e.getMessage());
      }
  }
  
  @Transactional
  public void deleteResource(String resourceId) {
      try {
          Map<String, Object> params = new HashMap<>();
          params.put("dataId", "ADP_Resource.deleteResource");
          Map<String, Object> data = new HashMap<>();
          data.put("resourceId", resourceId);
          params.put("data", data);
          deleteData.run(params);
          
          
        //先删除资源对应的角色关联信息
    	  Map<String, Object> params1 = new HashMap<>();
		  params1.put("dataId", "ADP_Resource.deleteRoleResourcesByResourceId");
		  Map<String, Object> data1 =  new HashMap<>();
		  data1.put("resourceId", resourceId);
		  params1.put("data", data1);
		  saveData.run(params1);
          
      } catch (Exception e) {
          log.error("删除资源失败，resourceId: {}", resourceId, e);
          throw new RuntimeException("删除资源失败：" + e.getMessage());
      }
  }

  private List<Resource> convertToResourceVOList(List<Map<String, Object>> list) {
      if (list == null || list.isEmpty()) {
          return new ArrayList<>();
      }
      return list.stream().map(this::convertToResourceVO).collect(Collectors.toList());
  }

  private Resource convertToResourceVO(Map<String, Object> map) {
      if (map == null) {
          return null;
      }
      Resource vo = new Resource();
      vo.setResourceId(getStringValue(map, "id"));
      vo.setParentId(getStringValue(map, "belongto"));
      vo.setResourceName(getStringValue(map, "resource_name"));
      vo.setResourceCode(getStringValue(map, "resource_code"));
      vo.setComponentPath(getStringValue(map, "component_path"));
      vo.setResourceType(getIntegerValue(map, "resource_type"));
      vo.setSortOrder(getIntegerValue(map, "sequence"));
      vo.setTittle(getStringValue(map, "text"));
      vo.setIcon(getStringValue(map, "iconcls"));
      vo.setShowBadge(getBooleanValue(map, "show_badge"));
      vo.setShowTextBadge(getStringValue(map, "show_text_badge"));
      vo.setIsHide(getBooleanValue(map, "is_hide"));
      vo.setIsHideTab(getBooleanValue(map, "is_hide_tab"));
      vo.setLink(getStringValue(map, "link"));
      vo.setIsIframe(getBooleanValue(map, "is_iframe"));
      vo.setKeepAlive(getBooleanValue(map, "keep_alive"));
      vo.setFixedTab(getBooleanValue(map, "fixed_tab"));
      vo.setIsInMainContainer(getBooleanValue(map, "is_in_main_container"));
      vo.setRoleCodes(getStringValue(map, "role_codes"));
      vo.setCreatorId(getStringValue(map, "creator_id"));
      vo.setCreatorName(getStringValue(map, "creator_name"));
      //vo.setCreateTime(getStringValue(map, "create_time"));
      vo.setUpdaterId(getStringValue(map, "updater_id"));
      vo.setUpdaterName(getStringValue(map, "updater_name"));
      //vo.setUpdateTime(getStringValue(map, "update_time"));
      return vo;
  }

  private Map<String, Object> convertToMap(ResourceDTO dto) {
      Map<String, Object> map = new HashMap<>();
      map.put("resourceId", dto.getResourceId());
      map.put("parentId", dto.getParentId());
      map.put("resourceName", dto.getResourceName());
      map.put("resourceCode", dto.getResourceCode());
      map.put("componentPath", dto.getComponentPath());
      map.put("resourceType", dto.getResourceType());
      map.put("sortOrder", dto.getSortOrder());
      map.put("title", dto.getTitle());
      map.put("icon", dto.getIcon());
      map.put("showBadge", dto.getShowBadge());
      map.put("showTextBadge", dto.getShowTextBadge());
      map.put("isHide", dto.getIsHide());
      map.put("isHideTab", dto.getIsHideTab());
      map.put("link", dto.getLink());
      map.put("isIframe", dto.getIsIframe());
      map.put("keepAlive", dto.getKeepAlive());
      map.put("fixedTab", dto.getFixedTab());
      map.put("isInMainContainer", dto.getIsInMainContainer());
      map.put("roleCodes", dto.getRoleCodes());
      return map;
  }

  private String getStringValue(Map<String, Object> map, String key) {
      Object value = map.get(key);
      return value != null ? value.toString() : null;
  }

  private Integer getIntegerValue(Map<String, Object> map, String key) {
      Object value = map.get(key);
      if (value == null) {
          return null;
      }
      if (value instanceof Number) {
          return ((Number) value).intValue();
      }
      return Integer.parseInt(value.toString());
  }

  private Boolean getBooleanValue(Map<String, Object> map, String key) {
      Object value = map.get(key);
      if (value == null) {
          return false;
      }
      if (value instanceof Boolean) {
          return (Boolean) value;
      }
      String valueStr = value.toString();
      if ("1".equals(valueStr) || "true".equalsIgnoreCase(valueStr)) {
          return true;
      }
      if ("0".equals(valueStr) || "false".equalsIgnoreCase(valueStr)) {
          return false;
      }
      return Boolean.parseBoolean(valueStr);
  }
    @Override
  public List<Resource> getPermissionListByUserId(String userId) {
        Map<String, Object> params = new HashMap<>();
        params.put("dataId", "ADP_Resource.getPermissionListByUserId");
        params.put("user_id", userId);
          @SuppressWarnings("unchecked")
		 List<Map<String, Object>> list = (List<Map<String, Object>>) queryForList.run(params);
        return convertToResourceVOList(list);
  }
}
