package com.sunsheen.hearken.Sunsheen_system.login.controller;



import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.Sunsheen_system.login.common.constant.R;
import com.sunsheen.hearken.Sunsheen_system.login.common.constant.ResponseCode;
import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.Resource;
import com.sunsheen.hearken.Sunsheen_system.login.service.ResourceService;
import com.sunsheen.hearken.Sunsheen_system.login.web.dto.ResourceDTO;
import static com.sunsheen.hearken.Sunsheen_system.login.common.constant.Const.SERVER_API_PATH;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping(SERVER_API_PATH + "/resource")
public class ResourceController {
	
	

    private final ResourceService resourceService;

    @GetMapping("/resources")
    public R<List<Resource>> getResourceList(
            @RequestParam(required = false) String parentId,
            @RequestParam(required = false) Integer resourceType) {
        try {
            List<Resource> resourceList = resourceService.getResourceList(parentId, resourceType);
            return  R.success(resourceList);
        } catch (Exception e) {
            log.error("获取资源列表失败", e);
            return R.failed(ResponseCode.INTERNAL_SERVER_ERROR,"获取资源列表失败",e.getMessage(),null);
        }
    }

    @GetMapping("/resources/{resourceId}")
    public R<Resource> getResourceById(@PathVariable String resourceId) {
        try {
            Resource resource = resourceService.getResourceById(resourceId);
            return R.success(resource);
        } catch (Exception e) {
            log.error("获取资源详情失败，resourceId: {}", resourceId, e);
            return R.failed(ResponseCode.INTERNAL_SERVER_ERROR,"获取资源详情失败",e.getMessage(),null);
        }
    }

    @PostMapping("/resources")
    public R<Void> createResource(@Valid @RequestBody ResourceDTO resourceDTO) {
        try {
            resourceService.createResource(resourceDTO);
            return R.success();
        } catch (Exception e) {
            log.error("创建资源失败", e);
            return R.failed(ResponseCode.INTERNAL_SERVER_ERROR,"创建资源失败", e.getMessage(),null);
        }
    }

    @PutMapping("/resources/{resourceId}")
    public R<Void> updateResource(@PathVariable String resourceId, @Valid @RequestBody ResourceDTO resourceDTO) {
        try {
            resourceService.updateResource(resourceId, resourceDTO);
            return R.success();
        } catch (Exception e) {
            log.error("更新资源失败，resourceId: {}", resourceId, e);
            return R.failed(ResponseCode.INTERNAL_SERVER_ERROR,"更新资源失败",e.getMessage(),null);
        }
    }

    @DeleteMapping("/resources/{resourceId}")
    public R<Void> deleteResource(@PathVariable String resourceId) {
        try {
            resourceService.deleteResource(resourceId);
            return R.success();
        } catch (Exception e) {
            log.error("删除资源失败，resourceId: {}", resourceId, e);
            return R.failed(ResponseCode.INTERNAL_SERVER_ERROR,"删除资源失败", e.getMessage(),null);
        }
    }
	
}
