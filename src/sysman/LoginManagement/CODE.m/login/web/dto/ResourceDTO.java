package  com.sunsheen.hearken.Sunsheen_system.login.web.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.sunsheen.hearken.Sunsheen_system.login.common.constant.ResourceTypeEnum;
import com.sunsheen.hearken.dev.util.StringUtil;

import lombok.Data;

@Data
public class ResourceDTO {
    private String resourceId;
    private String parentId = "0";
    private String resourceName;
    private String resourceCode;
    private String componentPath;
    private Integer resourceType;
    private Integer sortOrder;
    private String title;
    private String icon;
    private Boolean showBadge;
    private String showTextBadge;
    private Boolean isHide;
    private Boolean isHideTab;
    private String link;
    private Boolean isIframe;
    private Boolean keepAlive;
    private Boolean fixedTab;
    private Boolean isInMainContainer;
    
    
    private String roleCodes;
    private List<String> roles;
    
    
    
    
    private Long id;
    private String name;
    private String path;
    private String component;
    //private String title;
    //private String icon;
    //private String link;
    //private Boolean isIframe;
    //private Boolean isHide;
    //private Boolean isHideTab;
    //private Boolean keepAlive;
    private String authMark;
    private Boolean isAuthButton;
    private String parentPath;
    private Integer sort;
    private String status;
    private String createBy;
    private LocalDateTime createTime;
    private String updateBy;
    private LocalDateTime updateTime;
    
    public String getResourceName() {
    	return name;
    }
    public String getComponentPath() {
    	return component;
    }
    public Integer getSortOrder() {
    	return sort;
    }
    public String getResourceCode() {
    	return path;
    }
    public Integer getResourceType() {
    	if(isAuthButton!=null && isAuthButton) {
    		return ResourceTypeEnum.BUTTON.getCode();
    	}
    	
    	if(StringUtil.isEmpty(component)) {
    		return ResourceTypeEnum.DIRECTORY.getCode();
    	}
    	if(!StringUtil.isEmpty(link)) {
    		return ResourceTypeEnum.LINK.getCode();
    	}
    	
    	return ResourceTypeEnum.MENU.getCode();
    }
    
    public String getParentId() {
		return parentPath;
    }
    
    
    public String getRoleCodes() {
    	if(roles!=null && !roles.isEmpty()) {
    		 return String.join(",", roles);
    	}
    	return null;
    }
    
    
    
    
    
}
