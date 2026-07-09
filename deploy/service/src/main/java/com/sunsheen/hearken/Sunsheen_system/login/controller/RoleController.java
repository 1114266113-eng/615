package com.sunsheen.hearken.Sunsheen_system.login.controller;


import com.sunsheen.hearken.Sunsheen_system.login.common.constant.R;
import com.sunsheen.jfids.hearken.component.login.entity.Role;
import com.sunsheen.jfids.hearken.component.login.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.sunsheen.hearken.Sunsheen_system.login.common.constant.Const.SERVER_API_PATH;


@RestController
@RequiredArgsConstructor
@RequestMapping(SERVER_API_PATH + "/role")
public class RoleController {
	private final RoleService roleService;
	@GetMapping("/page")
	public R<List<Role>> getRolePageList() {
		List<Role> page = roleService.list();
		return R.success(page);
	}
}
