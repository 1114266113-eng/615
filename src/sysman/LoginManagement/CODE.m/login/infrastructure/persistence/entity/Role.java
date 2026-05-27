package com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity;

import java.io.Serial;
import java.io.Serializable;

import com.sunsheen.hearken.Sunsheen_system.login.common.constant.StatusEnum;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
//@TableName("sys_role")
public class Role extends BaseEntity implements Serializable {
  //@TableField(exist = false)
  @Serial private static final long serialVersionUID = 1L;

  //@TableId(value = "role_id", type = IdType.ASSIGN_ID)
  private String roleId;

  //@TableField(value = "role_code")
  private String roleCode;

  //@TableField(value = "role_name")
  private String roleName;

  //@TableField(value = "description")
  private String description;

  //@TableField(value = "enabled")
  private StatusEnum enabled;
}
