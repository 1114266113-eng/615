var HKBDP_HKDShare_ServiceTest_MoreShareDo = {
	//作者：Administrator
	//创建时间：2016-12-20 09:20:48
	//描述：
	Rest:function(){
		var keys="";
		
		var valid=FORM.valid("formQHJk");
		if(valid==true){
			var parentData=DIALOG.getParameter();
			var formData=FORM.getFormDataMapping("formQHJk");
			var str="dataCode,elements,rowCount,json,xml,jsonp,html,txt,array,userid,password";
			for(var key in formData){
				if(str.indexOf(key)>-1){
					delete(formData[key]);
				}
			}
			var url="?dataFormat=";
			var dataFormat=FORM.getRadioText("type");
			url+=dataFormat;
			url+="&sid="+parentData.servicecode;
			url+="&userid="+FORM.getFormValue("userid");
			url+="&pwd="+FORM.getFormValue("password");
			url+="&rowCount="+FORM.getFormValue("rowCount");
			url+="&isRest=T";
			url+="&isMore=T";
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
			dt.sid=parentData.service_id;
			dt.cid=FORM.getFormValue("dataCode");
			var address=window.location.href;
			var hostport=document.location.origin;
			FORM.setFormValue("url",hostport+"/MeteoBasicBD/data/webservice.svt"+url);
			var json=callService(dt)
			SERVER.getList(
					{
						sqlid:"MoreShareDo.selectZDs",
						data:{service_id:parentData.service_id},
						callBack:function(ret1){
							var dataItemInfo = new Array();
							var data=ret1;
							console.log(data[0]);
							var ele=data[0].elements;
							var codes,texts;
							if(ele[0].key=="code"){
								codes=ele[0].value.toUpperCase().split(",");
								texts=ele[1].value.split(",");
							}else{
								codes=ele[1].value.toUpperCase().split(",");
								texts=ele[0].value.split(",");
							}
							
							var content=json.content;
							for(var i=0;i<codes.length;i++){
								var myJson = {};
								
								myJson["code"] = codes[i];
								myJson["text"] = texts[i];
								dataItemInfo.push(myJson);
								content=content.replace(new RegExp(codes[i],'g'),texts[i]);
							}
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
						}
					}
				);
				GRID.reload("Grid_log","./data/GridData.svt?sqlid=Log.shareServiceLogSelect&service_id="+parentData.service_id);
		}else{
			MSG.alert("请把测试的必要条件填写完整!");
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:22:10
	//描述：
	choose:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridttKx"
		);
		if(gridData&&gridData!=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"MeteoManage/WebService/ServiceTest/ServiceTest/MoreShareDo.xhtml",
					window:window,
					width:1000,
					height:800,
					iconCls:"app_application_form_edit_png",
					title:"测试",
					data:gridData,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一条服务！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:20:48
	//描述：
	close:function(){
		var keys="";
			var parentData=DIALOG.getParameter();
			var formData=FORM.getFormDataMapping("formQHJk");
			var str="rowCount,json,xml,jsonp,html,txt,array,userid,password";
			for(var key in formData){
				if(str.indexOf(key)>-1){
					delete(formData[key]);
				}
			}
			var url="?dataFormat=";
			var dataFormat=FORM.getRadioText("type");
			url+=dataFormat;
			url+="&sid="+parentData.servicecode
			url+="&userid="+FORM.getFormValue("userid");
			url+="&pwd="+FORM.getFormValue("password");
			url+="&rowCount="+FORM.getFormValue("rowCount");
			url+="&isMore=T";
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
			dt.cid=FORM.getFormValue("dataCode");
			var address=window.location.href;
			var hostport=document.location.origin;
			FORM.setFormValue("url",hostport+"/demo/data/webservice.svt"+url);
			var json=callService(dt);
			SERVER.getList(
					{
						sqlid:"MoreShareDo.selectZDs",
						data:{service_id:parentData.service_id},
						callBack:function(ret1){
							var dataItemInfo = new Array();
							var data=ret1;
							console.log(data[0]);
							var ele=data[0].elements;
							var codes,texts;
							if(ele[0].key=="code"){
								codes=ele[0].value.toUpperCase().split(",");
								texts=ele[1].value.split(",");
							}else{
								codes=ele[1].value.toUpperCase().split(",");
								texts=ele[0].value.split(",");
							}
							
							var content=json.content;
							for(var i=0;i<codes.length;i++){
								var myJson = {};
								
								myJson["code"] = codes[i];
								myJson["text"] = texts[i];
								dataItemInfo.push(myJson);
								content=content.replace(new RegExp(codes[i],'g'),texts[i]);
							}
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
						}
					}
				);
				GRID.reload("Grid_log","./data/GridData.svt?sqlid=Log.shareServiceLogSelect&service_id="+parentData.service_id);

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
					hideField(ob);
					var formPanel = JFUI.getCmp("formQHJk");
					for(var i = 0 ; i < data.length ; i++){
						if(data[i].get("dataitemcode")=="dataCode"||data[i].get("dataitemcode")=="elements"){
							continue;
						}else if(data[i].get("dataitemcode")=="orderBy"){
							showField(ob);
							COMBO.reload("orderBy","./data/ComboData.svt?sqlid=MoreShareDo.query0",{service_id:DIALOG.getParameter().service_id});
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
				}
			}
		);

		return;
	}
,
	//作者：LQ
	//创建时间：2017-01-18 14:09:03
	//描述：
	selectCatelog:function(){
		// 得到表单的值 
		cid = FORM.getFormValue(
			"dataCode"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"elements",
			"./data/ComboData.svt?sqlid=OnlyShareDo.selectZDs",
			{cid:cid}
		);

		return;
	}
,
}
