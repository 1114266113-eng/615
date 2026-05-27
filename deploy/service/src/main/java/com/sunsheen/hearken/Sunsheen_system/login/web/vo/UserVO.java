package com.sunsheen.hearken.Sunsheen_system.login.web.vo;

import java.util.Set;

import com.sunsheen.hearken.Sunsheen_system.login.common.constant.GenderEnum;
import com.sunsheen.hearken.Sunsheen_system.login.common.constant.StatusEnum;
import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.BaseEntity;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class UserVO extends BaseEntity {
  public static int STATUS_ONLINE = 1;//在线
  public static int STATUS_OFFLINE = 2;//离线
  public static int STATUS_EXP = 3;//异常
  public static int STATUS_LOGOUT = 4;//注销
	
  private String userId;

  private String userName;

  private String realName;

  private String phone;

  private String email;

  private String avatar;

  private GenderEnum gender;

  private StatusEnum userStatus;

  private String intro;

  private Boolean isSuperAdmin;
  //状态
  private int status;

  /** 角色ID列表 */
  private Set<String> roleIds;
  
  
  public String getUserGender() {
     return gender == GenderEnum.FEMALE?"女":(gender == GenderEnum.MALE?"男":"未知");
  }
  public String getUserPhone() {
	  return phone;
  }
  public int getStatus() {
	  return STATUS_ONLINE;
  }
}
