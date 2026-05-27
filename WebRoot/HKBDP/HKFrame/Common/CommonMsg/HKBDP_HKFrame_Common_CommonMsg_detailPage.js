$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKBDP_HKFrame_Common_CommonMsg_detailPage = {
	//作者：51052
	//创建时间：2019-03-13 17:57:20
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		param = DIALOG.getParameter();
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"flag",
			param.flag
		);
		if(param.flag=='update'){
			// 调用sql语句返回Map（带参数） 
			SERVER.getMapWithParam(
				{
					sqlid:"SystemQuestion.selectQuestionById",
					data:{id:param.id},
					callBack:function(ret1){
						// 调用该构件将传入的Map对象转换成Json 
						formData = BASE.convertMapToJson(
							ret1
						);
						// 设置表单中所有表单项的值 
						FORM.setFormValues(
							"formXdZX",
							formData
						);
						//设置默认值
						var user_id = #{currUser.id};
						FORM.setFormValue("last_update_user_id",user_id);
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}else if(param.flag=='detail'){
			//隐藏按钮
			$$("buttonYq7y").setVisible(false);
			// 调用sql语句返回Map（带参数） 
			SERVER.getMapWithParam(
				{
					sqlid:"SystemQuestion.selectQuestionById",
					data:{id:param.id},
					callBack:function(ret1){
						// 调用该构件将传入的Map对象转换成Json 
						formData = BASE.convertMapToJson(
							ret1
						);
						// 设置表单中所有表单项的值 
						FORM.setFormValues(
							"formXdZX",
							formData
						);
						// 设置表单中所有表单项都启用或禁用 
						FORM.setDisabled(
							"formXdZX",
							true
						);
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}else if(param.flag=='insert'){
			// 随机生成指定长度的随机字符串（16进制） 
			uuid = STRINGUTIL.uuid(
				"32",
				"16"
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"id",
				uuid
			);
			//设置默认值
			var user_id = #{currUser.id};
			FORM.setFormValue("create_user_id",user_id);
			FORM.setFormValue("last_update_user_id",user_id);
		}else{
		}

		return;
	}
,
	//作者：51052
	//创建时间：2019-03-13 18:06:50
	//描述：
	save:function(){
		// 得到表单的值 
		flag = FORM.getFormValue(
			"flag"
		);
		// 得到表单的值 
		question_name = FORM.getFormValue(
			"question_name"
		);
		if(question_name==""){
			MSG.alert("问题名称不能为空！");
			return;
		}
		var checkQuery = "";
		var checkJson = {};
		if(flag == "insert"){
			checkQuery = "SystemQuestion.checkQuestionName";
			checkJson = {question_name:question_name};
		}else if(flag == "update"){
			checkQuery = "SystemQuestion.checkQuestionNameByOtherId";
			var id = FORM.getFormValue("id");
			checkJson = {question_name:question_name,id:id};
		}else{
			MSG.alert("无效操作类型！");
		}
		// 调用sql语句返回Map 
		SERVER.getMap(
			{
				sqlid:checkQuery,
				data:checkJson,
				callBack:function(ret){
					if(ret.get("nameCount") == 0){
						// 根据传入的表单名，取得该表单所有的值 
						param = FORM.getFormDataMapping(
							"formXdZX"
						);
						var flag = FORM.getFormValue("flag");
						var date = new Date();
						param.last_update_date = date;
						if(flag == "insert"){
							param.create_date = date;
						}
						HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
							[{formData:param,beanName:'com.sunsheen.hearken.common.commonmsg.system_question_solution',mode:flag}],
							[],
							{},
							function(ret){
								if(ret.get("retcode")=="1"){
									// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
									MSG.tip(
										ret.get("retmsg")
									);
									// 关闭对话框 
									DIALOG.close();
								}else{
									// 调用该构件弹出错误信息提示框 
									MSG.error(
										ret.get("retmsg")
									);
								}
							}
						);
					}else{
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							"该问题名称已存在！请检查！"
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
}
