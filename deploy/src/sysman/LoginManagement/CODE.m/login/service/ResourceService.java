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

package com.sunsheen.hearken.Sunsheen_system.login.service;

import java.util.List;

import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.Resource;
import com.sunsheen.hearken.Sunsheen_system.login.web.dto.ResourceDTO;



import jakarta.validation.Valid;

public interface ResourceService  {
	List<Resource> listByRoleList(List<String> roleList);
	  List<Resource> getPermissionListByUserId(String userId) ;
	
	List<Resource> list();
	List<Resource> getResourceList(String parentId, Integer resourceType);

	Resource getResourceById(String resourceId);


	void updateResource(String resourceId, @Valid ResourceDTO resourceDTO);

	void deleteResource(String resourceId);

	void createResource(@Valid ResourceDTO resourceDTO);
}
