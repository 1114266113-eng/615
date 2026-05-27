$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKDTS_SqoopManager_SqoopConfigMgr_SqoopConfigMgr = {
	//作者：51052
	//创建时间：2018-05-13 15:57:12
	//描述：
	addSave:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formData"
		);
		HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
			formData,
			"com.sunsheen.jfids.bigdata.hkdts.sqoopmanager.entity.in_sqoop_config",
			"insert",
			{},
			function(ret){
				if(ret.get("retcode")=="1"){
					// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
					MSG.tip(
						ret.get("retmsg")
					);
					// 重置表单 
					FORM.reset(
						"formData"
					);
					// 重新加载表格的数据 
					GRID.reload(
						"gridData"
					);
					// 顶部工具条按钮取消操作 
					TOPBAR.cancel();
				}else{
					// 调用该构件弹出错误信息提示框 
					MSG.error(
						ret.get("retmsg")
					);
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-13 15:49:48
	//描述：
	beforeAdd:function(){
		// 随机生成指定长度的随机字符串（16进制） 
		uuid = STRINGUTIL.uuid(
			"32",
			"16"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"sqoopconfigid",
			uuid
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-15 15:29:01
	//描述：
	beforeUpdate:function(){
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formData",
			false
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-15 15:29:59
	//描述：
	clickRow:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"gridData"
		);
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"formData",
			gridData
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-15 15:37:00
	//描述：
	deleteRow:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formData"
		);
		if(formData!=null&&formData!=""){
			HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
				formData,
				"com.sunsheen.jfids.bigdata.hkdts.sqoopmanager.entity.in_sqoop_config",
				"del",
				{},
				function(ret){
					if(ret.get("retcode")=="1"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							ret.get("retmsg")
						);
						// 重置表单 
						FORM.reset(
							"formData"
						);
						// 重新加载表格的数据 
						GRID.reload(
							"gridData"
						);
						// 顶部工具条按钮取消操作 
						TOPBAR.cancel();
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
				"请先选择一条数据！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-14 15:51:48
	//描述：
	doSqoop:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"gridData"
		);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.jfids.bigdata.hkdts.sqoopmanager.dosqoop.SqoopExecute",
				method:"doSqoop",
				data:gridData,
				callBack:function(ret){
					if(ret.get("retcode")=="200"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							ret.get("retmsg")
						);
					}else{
						// 调用该构件弹出错误信息提示框 
						MSG.error(
							ret.get("retmsg")
						);
					}
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-15 15:31:25
	//描述：
	update:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formData"
		);
		HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
			formData,
			"com.sunsheen.jfids.bigdata.hkdts.sqoopmanager.entity.in_sqoop_config",
			"update",
			{},
			function(ret){
				if(ret.get("retcode")=="1"){
					// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
					MSG.tip(
						ret.get("retmsg")
					);
					// 重置表单 
					FORM.reset(
						"formData"
					);
					// 重新加载表格的数据 
					GRID.reload(
						"gridData"
					);
					// 顶部工具条按钮取消操作 
					TOPBAR.cancel();
				}else{
					// 调用该构件弹出错误信息提示框 
					MSG.error(
						ret.get("retmsg")
					);
				}
			}
		);

		return;
	}
,
}
