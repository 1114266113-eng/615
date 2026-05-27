package com.sunsheen.gbd.excelimport.configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * 上下文基础抽象类
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2009-2050
 * @company:成都淞幸科技有限责任公司
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/2015-4-3
 */
 
public final class Context {
	protected final static String serialID="serialID";
	protected final static String startRow="startRow";
	protected final static String endRow="endRow";
	protected final static String userId="userId";
	protected final static String userName="userName";
	protected final static String orgId="orgId";
	protected final static String orgName="orgName";
	protected final static String roleId="roleId";
	protected final static String roleName="roleName";
	protected String retConfigId=null;
	protected String batchNum = "";
	protected Map<String,String> contextMap=new HashMap<String,String>();

	protected   Object session=null;
	/**
	 * 构造函数
	 */
	private Context(){
	}

	/**
	 * 返回上下文实例
	 * @return
	 */
	public static Context getContext(){
		return new Context();
	}

	public void addSession(Object session){
		this.session = session;
	}
	
	public Object getSession(){
		return this.session;
	}
	// ----------setter
	/**
	 * 设置导入序列号
	 * @param serialID
	 * @return
	 */
	public void addSerialID(String serialID){
		this.contextMap.put(Context.serialID,serialID);
	}

	/**
	 * @param startRow 导入起始行(startRow=0,1,2...,如果为-1则使用默认配置)
	 * @param endRow 导入结束行(endRow=0,1,2...,如果为-1则使用默认配置)
	 */
	public void addDatasource(int startRow,int endRow){
		this.contextMap.put(Context.startRow,String.valueOf(startRow));
		this.contextMap.put(Context.endRow,String.valueOf(endRow));
	}

	/**
	 * 添加用户
	 * @param id 用户Id
	 * @param name 用户名称
	 * @return
	 */
	public void addUser(String id,String name){
		this.contextMap.put(Context.userId,id);
		this.contextMap.put(Context.userName,name);
	}

	/**
	 * 添加(用户)组织
	 * @param id 组织Id
	 * @param name 组织名称
	 * @return
	 */
	public void addOrganization(String id,String name){
		this.contextMap.put(Context.orgId,id);
		this.contextMap.put(Context.orgName,name);
	}

	/**
	 * 添加(用户)角色
	 * @param id 角色Id
	 * @param name 角色名称
	 * @return
	 */
	public void addRole(String id,String name){
		this.contextMap.put(Context.roleId,id);
		this.contextMap.put(Context.roleName,name);
	}

	// ----------getter
	/**
	 * 返回导入序列号
	 * @return
	 */
	public String getSerialID(){
		if(null!=contextMap&&contextMap.containsKey(Context.serialID)){
			return contextMap.get(Context.serialID);
		}
		return "";
	}

	/**
	 * 返回导入起始行(如果为-1则使用默认配置)
	 * @return
	 */
	public String getStartRow(){
		if(null!=contextMap&&contextMap.containsKey(Context.startRow)){
			return contextMap.get(Context.startRow);
		}
		return "";
	}

	/**
	 * 返回导入结束行(如果为-1则使用默认配置)
	 * @return
	 */
	public String getEndRow(){
		if(null!=contextMap&&contextMap.containsKey(Context.endRow)){
			return contextMap.get(Context.endRow);
		}
		return "";
	}

	/**
	 * 获得用户Id
	 * @return
	 */
	public String getUserId(){
		if(null!=contextMap&&contextMap.containsKey(Context.userId)){
			return contextMap.get(Context.userId);
		}
		return "";
	}

	/**
	 * 获得用户名称
	 * @return
	 */
	public String getUserName(){
		if(null!=contextMap&&contextMap.containsKey(Context.userName)){
			return contextMap.get(Context.userName);
		}
		return "";
	}

	/**
	 * 获得组织Id
	 * @return
	 */
	public String getOrgId(){
		if(null!=contextMap&&contextMap.containsKey(Context.orgId)){
			return contextMap.get(Context.orgId);
		}
		return "";
	}

	/**
	 * 获得组织名称
	 * @return
	 */
	public String getOrgName(){
		if(null!=contextMap&&contextMap.containsKey(Context.orgName)){
			return contextMap.get(Context.orgName);
		}
		return "";
	}

	/**
	 * 获得角色Id
	 * @return
	 */
	public String getRoleId(){
		if(null!=contextMap&&contextMap.containsKey(Context.roleId)){
			return contextMap.get(Context.roleId);
		}
		return "";
	}

	/**
	 * 获得角色名称
	 * @return
	 */
	public String getRoleName(){
		if(null!=contextMap&&contextMap.containsKey(Context.roleName)){
			return contextMap.get(Context.roleName);
		}
		return "";
	}
	/**
	 * 获取错误数据文件路径配置
	 * @return
	 */
	public String getRetconfigid() {
		return retConfigId;
	}
	/**
	 * 设置错误数据文件路径配置
	 * @param retConfigId
	 */
	public void setRetconfigid(String retConfigId) {
		this.retConfigId =  retConfigId;
	}
	
	/**
	 * 获取批次号
	 * @return
	 */
	public String getBatchNum() {
		return batchNum;
	}
	/**
	 * 设置批次号
	 * @param batchNum
	 */
	public void setBatchNum(String batchNum) {
		this.batchNum = batchNum;
	}
	public String toString(){
		return this.contextMap.toString();
	}
}
