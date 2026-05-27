var HKBDP_HKDI_SemiStructureDataIn_SemiStructureDISecond_mainConfig = {
	//作者：10604
	//创建时间：2018-08-30 19:20:26
	//描述：
	dbSave:function(){
		if(FORM.valid("form")){
		var data = FORM.getFormDataMapping("form");
		var grids = GRID.getDatas("grid");
		SERVER.call({
				component:"ssdi.second.SemiStructedDiController",
				method:"dbsave",
				data:{form:data,grid:grids},
				callBack:function(ret){
					if(ret.get("retcode")==200){
						MSG.tip(ret.get("retmsg"));
						window.parent.DIALOG.close();
					}else{
						MSG.alert(ret.get("retmsg"));
					}
				}
			});
		}else{
			MSG.alert("请完善表单")
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-09-01 11:49:41
	//描述：
	filegetfoucs:function(){
		// 打开一个浮动的子窗口 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/SemiStructureDataIn/ResourceCfg/resourceTree.xhtml",
				window:"window",
				width:600,
				height:600,
				title:"资源目录",
				callBack:function(ret){
					console.log(ret);
					var id = ret.id;
					var classid = ret.dataclassid;
					var classname = ret.dataclassname;
					FORM.setFormValue("source_id",id);
					FORM.setFormValue("source_classid",classid);
					FORM.setFormValue("source_name",classname);
					var data= FORM.getFormDataMapping("form");
					GRID.reloadWithData("grid",data);
				}
			}
		);

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-29 15:41:30
	//描述：
	mongoChange:function(){
		var text= FORM.getComboText("intable");
		var connectionid = FORM.getFormValue("connectionid");
		var data = {toolFlag:"getTablesByDB",dbconnectionid:connectionid};
		 
			COMBO.reload("intablename",
			"./data/SSDIConfigServlet.svt",
			data)
		 

		return;
	}
,
	//作者：10604
	//创建时间：2018-09-04 10:25:05
	//描述：
	mongoOnReady:function(){
		setVisible('source_id',false);
		$$("source_id").allowBlank=true; 
		setVisible('source_classid',false);
		$$("source_classid").allowBlank=true; 

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-29 09:43:03
	//描述：
	onReady:function(){
		$dom("semiFrame_iframe").src = "/HKBDST/HKBDP/HKDI/SemiStructureDataIn/SemiStructureDISecond/ssdiConfigPage.xhtml";

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-29 09:55:21
	//描述：
	select:function(){
		var index = FORM.getFormValue("model");
		console.log(index);
		if(index=="1"){
			$dom("semiFrame_iframe").src = "/HKBDST/HKBDP/HKDI/SemiStructureDataIn/SemiStructureDISecond/ssdiConfigPage.xhtml";
		}else{
			$dom("semiFrame_iframe").src = "/HKBDST/HKBDP/HKDI/SemiStructureDataIn/SemiStructureDISecond/dataBaseConfig.xhtml";
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-29 17:40:25
	//描述：
	sourceGet:function(){
		var text= FORM.getComboText("intable");
		if(text==null||text.trim().length()==0){
			MSG.alert("请选择目标表");
			return;
		}else{}

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-30 16:27:01
	//描述：
	soureSelect:function(){
		var data = FORM.getFormDataMapping("form");
		GRID.reloadWithData("grid",data);
		COMBO.reload("targetCombo",
		"./data/TargetComboServlet.svt",data);

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-29 17:29:08
	//描述：
	targetChange:function(){
		var text= FORM.getComboText("intable");
		var data = {intable:text};
		GRID.reloadWithData("grid",data);

		return;
	}
,
}
