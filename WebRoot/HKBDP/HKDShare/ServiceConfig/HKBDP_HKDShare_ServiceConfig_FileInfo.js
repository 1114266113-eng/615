$import("ui/jfui/ext/uuid.js");
var HKBDP_HKDShare_ServiceConfig_FileInfo = {
	//作者：Administrator
	//创建时间：2017-01-06 10:09:25
	//描述：
	onready:function(node){
		var nodeValues = "";

		// 在子窗口中获取父窗口传入的参数 
		param = DIALOG.getParameter();
		if(param.flag!='update'){
			// 随机生成指定长度的随机字符串（16进制） 
			aut = STRINGUTIL.uuid(
				"16",
				"16"
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"service_id",
				aut
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"service_type",
				param.code
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"service_typename",
				param.text
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"serviceway_name",
				"文件访问"
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"serviceway",
				"thefile"
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"type_id",
				param.code
			);
			var myDate = new Date();
			var year=myDate.getFullYear(); 
			var month=myDate.getMonth()+1;
			var day=myDate.getDate(); 
			var hour=myDate.getHours();
			var minutes=myDate.getMinutes(); 
			var seconds=myDate.getSeconds();
			var nowDate=year+"-"+month+"-"+day+" "+hour+":"+minutes+":"+seconds;
			var lastDate="2099-12-31 23:59:59";
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"startdate",
				nowDate
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"enddate",
				lastDate
			);
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"GridRes",
				"./data/GridData.svt?sqlid=DataTree.queryResByAut",
				{id:aut}
			);
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"EditGridItem",
				"./data/GridData.svt?sqlid=Item.shareServiceItemSelect",
				{id:aut}
			);
		}else{
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"dataForm",
				param
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"type_id",
				param.type_id
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"servicecode",
				true
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"apply_type",
				true
			);
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"GridRes",
				"./data/GridData.svt?sqlid=DataTree.queryResByAut",
				{id:param.service_id}
			);
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"EditGridItem",
				"./data/GridData.svt?sqlid=Item.shareServiceItemSelect",
				{id:param.service_id}
			);
		}

		return;
	}
,
}
