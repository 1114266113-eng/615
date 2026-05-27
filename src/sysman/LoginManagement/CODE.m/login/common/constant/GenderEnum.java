package com.sunsheen.hearken.Sunsheen_system.login.common.constant;

import com.fasterxml.jackson.annotation.JsonValue;
import com.sunsheen.hearken.Sunsheen_system.login.common.enumdict.EnumDict;
import com.sunsheen.hearken.Sunsheen_system.login.common.enumdict.IEnumDict;

import lombok.Getter;

@Getter
@EnumDict(value = "gender", displayName = "性别")
public enum GenderEnum implements IEnumDict {
  MALE(0, "女"),
  FEMALE(1, "男"),
  UNKNOWN(2, "未知");

  @JsonValue  private final Integer value;

  private final String label;

  GenderEnum(Integer value, String label) {
    this.value = value;
    this.label = label;
  }
}
