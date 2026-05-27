package com.sunsheen.hearken.Sunsheen_system.login.web.dto;

import java.util.Set;

import com.sunsheen.hearken.Sunsheen_system.login.common.constant.GenderEnum;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

//@EqualsAndHashCode(callSuper = true)
@Data
public class UserDTO  {
  private String id;

  @NotNull(message = "用户账号不能为空")
  private String account;

  @NotNull(message = "姓名不能为空")
  private String name;

  private String phone;

  private String email;

  private String avatar;

  private GenderEnum gender;

  private String intro;

  /** 角色ID列表 */
  private Set<String> roleIds;
  
  
  public void setGender(String userGender) {
	  if(GenderEnum.MALE.getLabel().equals(userGender)) {
		  gender = GenderEnum.MALE;
	  }else if(GenderEnum.FEMALE.getLabel().equals(userGender)) {
		  gender = GenderEnum.FEMALE;
	  }else {
		  gender = GenderEnum.UNKNOWN;
	  }
  }
  
  public void setRoles(Set<String> userRoles) {
	  roleIds = userRoles;
  }
  
}
