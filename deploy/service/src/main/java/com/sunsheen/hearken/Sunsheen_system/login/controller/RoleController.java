package com.sunsheen.hearken.Sunsheen_system.login.controller;



import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.Sunsheen_system.login.common.constant.R;
import com.sunsheen.hearken.Sunsheen_system.login.infrastructure.persistence.entity.Role;
import com.sunsheen.hearken.Sunsheen_system.login.service.RoleService;
import static com.sunsheen.hearken.Sunsheen_system.login.common.constant.Const.SERVER_API_PATH;

import lombok.RequiredArgsConstructor;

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
