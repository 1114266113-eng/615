<?xml version="1.0" encoding="UTF-8"?>
<dataMap namespace="ADP_User" description="系统用户相关数据操作">
    
    <database id="selectByAccount" resultMap="java.util.HashMap" description="通过用户账号查询用户信息">
		select * from sv_user where account=:account
	</database>
    <database id="selectById" resultMap="java.util.HashMap" description="通过用户ID查询用户信息">
		select * from sv_user where id=:id
	</database>
    <database id="extInfoByAccount" resultMap="java.util.HashMap" description="通过用户账号查询用户其他扩展信息">
		select * from sv_user_ext where user_account=:account
	</database>
    <database id="extInfoById" resultMap="java.util.HashMap" description="通过用户Id查询用户其他扩展信息">
		select * from sv_user_ext where user_id=:id
	</database>
    <database id="getCurrtentUser" resultMap="java.util.HashMap" description="通过当前用户Id查询用户其信息">
		select * from sv_user where id=$S.user_id
	</database>
</dataMap>