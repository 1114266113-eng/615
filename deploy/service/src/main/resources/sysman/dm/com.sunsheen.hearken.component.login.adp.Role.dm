<?xml version="1.0" encoding="UTF-8"?>
<dataMap namespace="ADP_Role" description="系统角色相关数据操作">
    
    <database id="selectByUserId" resultMap="java.util.HashMap" description="通过用户ID查询用户角色信息">
		select * from sv_user_role where user_id=:user_id
	</database>
    <database id="selectByUserAccount" resultMap="java.util.HashMap" description="通过用户账号查询用户角色信息">
		select * from sv_user_role where user_account=:user_account
	</database>
    <database id="selectAll" resultMap="java.util.HashMap" description="查询所有用户角色信息">
		select * from sv_role
	</database>
    <database id="selectByResourceId" resultMap="java.util.HashMap" description="通过资源ID查询绑定的角色信息">
		select * from ts_role_resource where resource_id=:resourceId
	</database>
</dataMap>