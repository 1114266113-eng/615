$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKBDP_HKResCatalog_ResourceManage_Resource_ItemUpdate = {
	//作者：l
	//创建时间：2016-06-28 11:45:37
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		jso = DIALOG.getParameter();
		if(jso.mode=='update'){
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"name_item",
				jso.name_item
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"name",
				jso.name
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"length",
				jso.length
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"datatype",
				jso.datatype
			);
			//设置数据类型
			var datatypename = jso.datatype;
			var datal = jso.length;
			
			var dataj = "0";
			if(datal == ""){
				dataj = "";
			}else{
				
				if(datatypename.indexOf(",")!=-1){
					dataj = jso.datatype.substring(jso.datatype.indexOf(",")+1,jso.datatype.indexOf(")"));
				}else{
					dataj = "";
				}
				if(datatypename.indexOf("(")!=-1){
					datatypename = datatypename.substring(0,datatypename.indexOf("("));
				}
			}
			/*
			if(datatypename.indexOf("(")!=-1){
				datatypename = datatypename.substring(0,datatypename.indexOf("("));
				
				if(jso.datatype.indexOf(",")!=-1){
					dataj = jso.datatype.substring(jso.datatype.indexOf(",")+1,jso.datatype.indexOf(")"));
					datal = jso.datatype.substring(jso.datatype.indexOf("(")+1,jso.datatype.indexOf(","));
				}else{
					datal = jso.datatype.substring(jso.datatype.indexOf("(")+1,jso.datatype.indexOf(")"));
				}
			}
			
			*/
			FORM.setFormValue("datatypename",datatypename);
			FORM.setFormValue("length",datal);
			FORM.setFormValue("lengthj",dataj);
			//设置精度是否可见
			if(datatypename == "number"||datatypename=="numeric"){
				FORM.setFieldVisible("lengthj",true);
			}else{
				FORM.setFieldVisible("lengthj",false);
			}
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"comdataitemid",
				jso.dataitemid
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"revitemid",
				jso.revitemid
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"mode",
				jso.mode
			);
		}else{
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"mode",
				jso.mode
			);
		}

		return;
	}
,
	//作者：l
	//创建时间：2016-06-20 19:14:50
	//描述：
	reset:function(){
		// 重置表单 
		FORM.reset(
			"formt93G"
		);

		return;
	}
,
	//作者：l
	//创建时间：2016-06-27 11:01:43
	//描述：
	save:function(){
		// 验证id为formId的表单的输入是否合法 
		da = FORM.valid(
			"formt93G"
		);
		if(da){
			// 在子窗口中获取父窗口传入的参数 
			paData = DIALOG.getParameter();
			// 根据传入的表单名，取得该表单所有的值 
			data = FORM.getFormDataMapping(
				"formt93G"
			);
			// 新增JSON键值对 
			data = JSONUTIL.put(
				data,
				"rescataid",
				paData.id
			);
			//判断中文名中是否含有特殊字符
			var vName = data.name;
			if(data.name.indexOf(";")>-1||data.name.indexOf(",")>-1){
				MSG.alert("字段中文名处不能含有如;,的特殊字符！");
				return;
			}
			
			
			//判断长度和精度
			if(data.length == 0){//若长度为0
				//将长度和精度均设置为0
				data.length = "";
				data.lengthj = "";
			}else{
				data.length = data.length + "";
			}
			//---->19.6.3 解决错误的长度限制
			//else if(parseInt(data.length)>38){
			//	MSG.alert("长度不在取值范围内！");
			//	return;
			//}else if(parseInt(data.lengthj)<-84 || parseInt(data.lengthj)>127){
			//	MSG.alert("精度不在取值范围内！");
			//	return;
			//}
			//19.6.3 解决错误的长度限制<------------------
			
			//组装datatype
			if(data.datatypename == "number"||data.datatypename == "numeric"){
				if(data.length==""){
					data.datatype = data.datatypename;
				}else{
					if(data.lengthj==""){
						data.datatype = data.datatypename+"("+data.length+")";
					}else{
						data.datatype = data.datatypename+"("+data.length+","+data.lengthj+")";
					}
				}
			}
			if(data.rescataid == ""||data.comdataitemid == ""){
				MSG.alert("保存失败！资源目录id或元数据id丢失！请检查！");
				MSG.showJson(data);
				return;
			}
			HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
				[{formData:data,sqlId:'ComClassItemRel.updateItemById'}],
				[],
				{},
				function(ret){
					if(ret.get("retcode")=="1"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							"操作成功！"
						);
						// 关闭对话框 
						DIALOG.close();
					}else{
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							ret.get("retmsg")
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"表单验证失败"
			);
		}

		return;
	}
,
}
