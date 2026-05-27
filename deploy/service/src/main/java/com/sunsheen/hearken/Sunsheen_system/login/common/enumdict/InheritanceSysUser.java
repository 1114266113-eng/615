package com.sunsheen.hearken.Sunsheen_system.login.common.enumdict;

import com.sunsheen.hearken.dev.api.bean.SysUser;

import lombok.Data;
@Data
public class InheritanceSysUser extends SysUser {

    String departmentId;
    String departmentName;
    String ip;



}
