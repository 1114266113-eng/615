$import("ui/jfui/ext/uuid.js");
var HKBDP_HKResCatalog_ResCatalogManage_getcode = {
	//作者：Administrator
	//创建时间：2016-01-29 11:14:00
	//描述：
	addBefore:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"form2IcV"
		);
		// 重置表单 
		FORM.reset(
			"form2IcV"
		);
		if(formData.id!=null&&formData.id!=""){
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"form2IcV",
				{grade:1+parseInt(formData.grade),belongtotext:formData.text,belongto:formData.id,belongtocode:formData.belongtocode}
			);
			// 得到表单的值 
			id = FORM.getFormValue(
				"belongto"
			);
			// 得到表单的值 
			code = FORM.getFormValue(
				"belongtocode"
			);
			// 得到表单的值 
			grade = FORM.getFormValue(
				"grade"
			);
		}else{
			// 得到表单的值 
			id = FORM.getFormValue(
				"selectmqdd"
			);
			// 返回下拉框的显示值 
			text = FORM.getComboText(
				"selectmqdd"
			);
			var code = "";
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"form2IcV",
				{grade:2,belongto:id,belongtotext:text}
			);
			// 得到表单的值 
			grade = FORM.getFormValue(
				"grade"
			);
		}
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.gbd.rs.restypecontrols.GetCode",
				method:"selectcode",
				data:[{id:id,grade:grade,code:code}],
				callBack:function(ret){
					if(ret.get("code") && ret.get("code")!=""){
						var retcode=code+ret.get("code");
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"code",
							retcode
						);
					}else{
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							"已达上限、无法继续新增！"
						);
						// 顶部工具条按钮取消操作 
						TOPBAR.cancel();
					}
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 11:14:00
	//描述：
	addBeforenew:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"form2IcV"
		);
		// 重置表单 
		FORM.reset(
			"form2IcV"
		);
		if(formData.id!=null&&formData.id!=""){
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"form2IcV",
				{grade:1+parseInt(formData.grade),belongtotext:formData.text,belongto:formData.id,belongtocode:formData.belongtocode}
			);
			// 得到表单的值 
			id = FORM.getFormValue(
				"belongto"
			);
			// 得到表单的值 
			code = FORM.getFormValue(
				"belongtocode"
			);
			// 得到表单的值 
			grade = FORM.getFormValue(
				"grade"
			);
		}else{
			// 得到表单的值 
			id = FORM.getFormValue(
				"selectmqdd"
			);
			// 返回下拉框的显示值 
			text = FORM.getComboText(
				"selectmqdd"
			);
			var code = "";
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"form2IcV",
				{grade:2,belongto:id,belongtotext:text}
			);
			// 得到表单的值 
			grade = FORM.getFormValue(
				"grade"
			);
		}
		// 随机生成指定长度的随机字符串（16进制） 
		uuid = STRINGUTIL.uuid(
			"32",
			"16"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"code",
			uuid
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"saveType",
			"add"
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"memo",
			false
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"text",
			false
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"sequence",
			false
		);

		return;
	}
,
}
