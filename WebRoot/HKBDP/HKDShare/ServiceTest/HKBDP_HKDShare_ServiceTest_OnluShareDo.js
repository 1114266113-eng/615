var HKBDP_HKDShare_ServiceTest_OnluShareDo = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-12-20 09:20:48
	//描述：
	Rest:function(){
		var keys="";
		
		var valid=FORM.valid("formQHJk");
		if(valid==true){
			var parentData=DIALOG.getParameter();
			var formData=FORM.getFormDataMapping("formQHJk");
			var str="dataCode,elements,rowCount,json,xml,jsonp,html,txt,array,name_item,types";
			for(var key in formData){
				if(str.indexOf(key)>-1){
					delete(formData[key]);
				}
			}
			var url="?dataFormat=";
			var dataFormat=FORM.getRadioText("type");
			url+=dataFormat;
			url+="&sid="+parentData.servicecode;
			var dataCode=FORM.getFormValue("dataCode");
			url+="&dataCode="+dataCode;
			var elements=FORM.getFormValue("elements");
			url+="&elements="+elements;
			url+="&rowCount="+FORM.getFormValue("rowCount");
			url+="&isRest=T";
			var dt={};
			for(var key in formData){
				if(formData[key]!=""){
					url+="&"+key+"="+formData[key];
					dt[key]=formData[key];
					if(keys==""){
						keys=key;
					}else{
						keys+=","+key;
					}
				}
			}
			var url2=url+"&isTest=T";
			dt.keys=keys;
			dt.url=url2;
			dt.sid=parentData.service_id;
			dt.cid=FORM.getFormValue("dataCode");
			var address=window.location.href;
			var hostport=document.location.origin;
			FORM.setFormValue("url",hostport+"/demo/data/webservice.svt"+url);
			var json=callService(dt)
			var dataItemInfo = new Array();
			var texts=$$("elements").getRawValue().split(",");
			var codes=elements.toUpperCase().split(",");
			var content=json.content;
			for(var i=0;i<codes.length;i++){
				var myJson = {};
				myJson["code"] = codes[i];
				myJson["text"] = texts[i];
				dataItemInfo.push(myJson);
				content=content.replace(new RegExp(codes[i],'g'),texts[i]);
			}
			//$.post("view.html", {content:content});
			FORM.setFormValue("content",content);
			$$("myPanel").href("view.html");
			var grid = JFUI.getCmp("dataGrid");
			var store = grid.getStore();
			//store.remove();
			var cmItems = [];
			cmItems = grid.getColumnModel().config;
			if(cmItems.length>1){
				cmItems=new Array(cmItems[0]);
			}
			for(var i=0; i<dataItemInfo.length; i++){
					var cmConfig = {
						header: dataItemInfo[i].text,
						dataIndex: dataItemInfo[i].code,
						width: 80,
						sortable: true,
						hidden: false
					};
					cmItems.push(cmConfig);
			}
			
			var cm = new JFUI.grid.ColumnModel(cmItems);
			GRID.reload("dataGrid","./data/getData.svt?sql="+json.sql);
			grid.reconfigure(store, cm);
			GRID.reload("Grid_log","./data/GridData.svt?sqlid=Log.shareServiceLogSelect&service_id="+parentData.service_id);
		}else{
			MSG.alert("请把测试的必要条件填写完整!");
		}

		return;
	}
,
	//作者：LQ
	//创建时间：2017-01-23 17:36:16
	//描述：
	ViewOnReady:function(){
		var content=URL.getParameter("content");
		MSG.alert(content);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:20:48
	//描述：
	close:function(){
		var keys="";
		
		var valid=FORM.valid("formQHJk");
		if(valid==true){
			var parentData=DIALOG.getParameter();
			var formData=FORM.getFormDataMapping("formQHJk");
			var str="dataCode,elements,rowCount,json,xml,jsonp,html,txt,array,name_item,types";
			for(var key in formData){
				if(str.indexOf(key)>-1){
					delete(formData[key]);
				}
			}
			var url="?dataFormat=";
			var dataFormat=FORM.getRadioText("type");
			url+=dataFormat;
			url+="&sid="+parentData.servicecode;
			var dataCode=FORM.getFormValue("dataCode");
			url+="&dataCode="+dataCode;
			var elements=FORM.getFormValue("elements");
			url+="&elements="+elements;
			url+="&rowCount="+FORM.getFormValue("rowCount");
			var dt={};
			for(var key in formData){
				if(formData[key]!=""){
					url+="&"+key+"="+formData[key];
					dt[key]=formData[key];
					if(keys==""){
						keys=key;
					}else{
						keys+=","+key;
					}
				}
			}
			dt.keys=keys;
			var url2=url+"&isTest=T";
			dt.url=url2;
			var address=window.location.href;
			var hostport=document.location.origin;
			FORM.setFormValue("url",hostport+"/HKBDST/data/webservice.svt"+url);
			var json=callService(dt)
			var dataItemInfo = new Array();
			var texts=$$("elements").getRawValue().split(",");
			var codes=elements.toUpperCase().split(",");
			var content=json.content;
			for(var i=0;i<codes.length;i++){
				var myJson = {};
				myJson["code"] = codes[i];
				myJson["text"] = texts[i];
				dataItemInfo.push(myJson);
				content=content.replace(new RegExp(codes[i],'g'),texts[i]);
			}
			//$.post("view.html", {content:content});
			FORM.setFormValue("content",content);
			$$("myPanel").href("view.html");
			var grid = JFUI.getCmp("dataGrid");
			var store = grid.getStore();
			//store.remove();
			var cmItems = [];
			cmItems = grid.getColumnModel().config;
			if(cmItems.length>1){
				cmItems=new Array(cmItems[0]);
			}
			for(var i=0; i<dataItemInfo.length; i++){
					var cmConfig = {
						header: dataItemInfo[i].text,
						dataIndex: dataItemInfo[i].code,
						width: 80,
						sortable: true,
						hidden: false
					};
					cmItems.push(cmConfig);
			}
			
			var cm = new JFUI.grid.ColumnModel(cmItems);
			if(json.sql!=""&&json.sql!=undefined){
				GRID.reload("dataGrid","./data/getData.svt?sql="+json.sql);
			}
			GRID.reload("Grid_log","./data/GridData.svt?sqlid=Log.shareServiceLogSelect&service_id="+parentData.service_id);
			grid.reconfigure(store, cm);
		}else{
			MSG.alert("请把测试的必要条件填写完整!");
		}

		return;
	}
,
	//作者：LQ
	//创建时间：2017-02-08 09:08:01
	//描述：
	exportExcel:function(){
		// 将页面上的GridPanel导成Excel 
		GRID.gridtoExcel(
			"dataGrid",
			"导出数据"
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-18 16:37:33
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		datas = DIALOG.getParameter();
		// 调用sql语句返回Map 
		SERVER.getList(
			{
				sqlid:"OnlyShareDo.onready",
				data:datas,
				callBack:function(ret1){
					var data=ret1;
					var ob=JFUI.getCmp("orderBy");
					var gp=JFUI.getCmp("groupBy");
					hideField(ob);
					var formPanel = JFUI.getCmp("formQHJk");
					for(var i = 0 ; i < data.length ; i++){
						if(data[i].get("dataitemcode")=="dataCode"||data[i].get("dataitemcode")=="elements"){
							continue;
						}else if(data[i].get("dataitemcode")=="orderBy"){
							showField(ob);
						}else{
							var fd= new JFUI.form.TextField({name:data[i].get("dataitemcode"),id:data[i].get("dataitemcode"),fieldLabel:data[i].get("dataitemname"),width:280,emptyText:data[i].get("examples")});
							formPanel.items.add(formPanel.items.getCount(), fd);//添加textfield
							formPanel.doLayout();
							var textid="#"+data[i].get("dataitemcode");
							$(textid).attr("title",data[i].get("content"));//悬浮窗提示
						}
						
					}
						//隐藏表单项
						function hideField(field){
							 field.disable();// for validation
							 field.hide();
							 field.getEl().up('.x-form-item').setDisplayed(false); // hide label
					 	}
					 	//显示表单项
						function showField(field)
						 {
							 field.enable();
							 field.show();
							 field.getEl().up('.x-form-item').setDisplayed(true);// show label
						 }
					// 清空原combo的数据，重新加载url，重载下拉列表数据 
					COMBO.reload(
						"dataCode",
						"./data/ComboData.svt?sqlid=OnlyShareDo.selectCatalogByService",
						datas
					);
				}
			}
		);

		return;
	}
,
	//作者：LQ
	//创建时间：2017-02-17 09:21:53
	//描述：
	selectGroupBy:function(){
		var type=DIALOG.getParameter().apply_type;
		var cid=FORM.getFormValue("dataCode");
		var result=FORM.getFormValue("elements").split(",");
		var gridJsons2="";
		for(var i=0;i<result.length;i++){
		if(result[i]!=""&&result[i]!=null)
		  gridJsons2="'"+result[i]+"',"+gridJsons2;
		}
		gridJsons2=gridJsons2.substr(0,gridJsons2.length-1);
		//判断是否是统计
		if(type=="11"){
			var zdArray=FORM.getFormValue("elements").split(",");
			var zds="'";
			for(var i=0;i<zdArray.length;i++){
				if(zds=="'"){
					zds+=zdArray[i]+"'";
				}else{
					zds+=",'"+zdArray[i]+"'";
				}
			}
			//COMBO.reload("orderBy","./data/ComboData.svt?sqlid=OnlyShareDo.selectGroupBy",{cid:cid,zds:zds});
			COMBO.reload("orderBy","./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",{cid:cid,zds:zds,type:"onlyShareDoSelectGroupBy"})
		}
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.jfids.bigdata.hkdshare.servicetest.ServiceTest",
				method:"getNameItem",
				data:{Jsons2:gridJsons2,cid:cid},
				callBack:function(ret1){
					// 调用该构件将传入的Map对象转换成Json 
					retjson = BASE.convertMapToJson(
						ret1
					);
					FORM.setFormValue("name_item",retjson.name_item);
				}
			}
		);

		return;
	}
,
}
