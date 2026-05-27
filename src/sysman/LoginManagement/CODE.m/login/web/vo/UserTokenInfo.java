/*
 * Proprietary Software License
 *
 * Copyright (c) 2025 iboot
 *
 * This software and its associated documentation ("Software") are proprietary property of iboot.
 * Without explicit written permission from iboot, no individual or entity may:
 *
 * 1. Copy, modify, merge, publish, distribute, sublicense, or sell copies of the Software;
 * 2. Reverse engineer, decompile, or disassemble the Software;
 * 3. Remove or alter any copyright notices or other proprietary markings in the Software;
 * 4. Use the Software for any commercial purposes.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL
 * IBOOT BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN
 * ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION
 * WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 *
 * The Software may not be used without explicit written permission from iboot.
 * Author: tangsc.
 */

package com.sunsheen.hearken.Sunsheen_system.login.web.vo;

import java.util.List;
import java.util.Map;

import cn.dev33.satoken.stp.SaTokenInfo;
import lombok.Data;

@Data
public class UserTokenInfo {

	/**
	 * 数据库中角色列扩展数据的前缀
	 */
	public static final String ROLE_PREFIX = "R_";
	
	/** 用户 id */
	private String id;

	/** 用户名 */
	private String account;

	/** 真实姓名 */
	private String name;
	private String email;

	/**
	 * 头像地址
	 */
	private String avatar;

	/** 角色列表 */
	private List<String> roles;

	/** sa-token 登录信息 */
	private SaTokenInfo saTokenInfo;
	/**
	 * 扩展业务信息
	 */
	private Map<String, Object> extra;

	public String getUserId() {
		return id;
	}

	public String getUserName() {
		return name;
	}

	public String getToken() {
		return saTokenInfo != null ? saTokenInfo.getTokenValue() : null;
	}

}
