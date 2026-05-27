package com.sunsheen.hearken.Sunsheen_system.login.controller;

import org.springframework.util.Assert;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.sunsheen.hearken.Sunsheen_system.login.common.constant.R;



//@RequiredArgsConstructor
//@RestController
//@RequestMapping(SERVER_API_PATH + "/sys")
public class SysDataConfigController {
  //private final SysDataConfigService sysDataConfigService;
  @GetMapping("/public/data-config")
  public R<Object> getPublicData(@RequestParam String dataKey) {
	  Assert.notNull(dataKey, "dataKey不能为空");
	  Object data = null;//sysDataConfigService.getPublicData(dataKey);
    return R.success(data);
  }
}
