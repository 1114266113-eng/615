$import("ui/jfui/ext/uuid.js");
var HKBDP_HKResCatalog_ResourceManage_ResourcePublish_CatalogsPublish = {
	//作者：51052
	//创建时间：2018-07-05 17:46:29
	//描述：
	getTables:function(){
		// 得到表单的值 
		sourceConnect = FORM.getFormValue(
			"sourceConnect"
		);
		//ajax
		var catalogtype = FORM.getFormValue("catalogType");
		//先清空表格
		GRID.removeAllRow("sourceTableGrid");
		$.ajax({
		    type: "POST",
		    url: "./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
		    data: {
		        type:"getTablesList",connect_id:sourceConnect
		    },
		    dataType: "json",
		    success: function(data, textStatus, jqXHR) {
				
				//判断是否有异常
				//console.info(data);
				for(var i =0;i<data.length;i++){
					var rowData = {sourceTableName:data[i].code,targetTableName:data[i].code,catalogName:data[i].code,catalogType:catalogtype,catalogId:STRINGUTIL.uuid("32","16")}
					EDITGRID.addRowAfter("sourceTableGrid",rowData);
				}
				/*
		        var obj = JSON.parse(data);
		        if(obj.code=="500"){
		        	FORM.setFormValue("sqlDoResult",obj.msg);
		        	GRID.removeAllRow("sqlDoResultTableData");
		        	document.getElementById('thePage').innerHTML =0;
		        	myMask.hide();
		        	return;
		        }
		        var cols = [];
		        if (obj != null && obj.length > 0) {
		            var o = obj[0];
		            for (i in o) {
		               if (i.split(".").length>1) {
		            	 cols.push(i.split(".")[1]);
		            	} else {
		            	cols.push(i.split(".")[0]);
		            	}
		            }
		        }
		*/
		       
		    }
		});
		// 随机生成指定长度的随机字符串（16进制） 
		eeee = STRINGUTIL.uuid(
			"16",
			"16"
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-07-05 19:50:05
	//描述：
	publishCatalogsAndCreateTables:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"catalogMsgForm"
		);
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"sourceTableGrid"
		);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hkbg.rs.catalog.publish.Publish",
				method:"publishs",
				data:[formData,gridData]
			}
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-13 09:12:40
	//描述：
	showCatalogType:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResourceManage/Resource/catalogTypeChoose.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"资源分类选择",
				data:{id:'0'},
				maximizable:1,
				minimizable:1,
				callBack:function(gridDatas){
					if(gridDatas){
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"catalogTypeName",
							gridDatas[0].typename
						);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"catalogType",
							gridDatas[0].id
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
