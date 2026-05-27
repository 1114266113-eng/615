//得到单选按钮的id值，再与form表进行比较，若表单的后半部分和单选按钮的后半部门相同，即不禁用

var dataconfigdb ={
	nowData:{
		source_table_name : ""
	},
    value:{
        oracleYearLen:8,
        dataType: {
        		mysql:{
                    type:"2",
        			char:['CHAR','VARCHAR','BINARY','VARBINARY','ENUM','SET'],
        			number:['float','int'],
        			date:['date','timestamp','datetime'],
        		},
        		oracle:{
                    type:"1",
        			char:['char','varchar2'],
        			number:['number'],
        			date:['date','timestamp','datetime'],
        		},
        		sqlServer:{
                    type:"3",
        			char:['char','varchar','nvarchar'],
        			number:['int','smallint','float','real'],
        			date:['datetime','Smalldatetime','datetime2','date'],
        		},
        		postgres:{
                    type:"4",
        			char:['varchar','char'],
        			number:['integer','bigint'],
        			date:['date','time '],
        		}
        }
    },
    init:function(){
        //调用 + 的函数 处理数据库连接方式
        this.formDB.doAddTimeValue();
        this.formDB.setInitData();  //设置初始化值
        //console.log("huangjunquan");
        //dataconfigdb.doMappings.doGetMappingData(); //设置初始化值 表格数据
    }
    ,
    //清空表单的值
    resetFormData: function (formId) {
        FORM.reset(formId);
    }

    ,
    //保存数据
    savadata:function(){
        var _this = this,values = _this.value;
        if(values.currRadioId !=""){
            var bool = FORM.valid(values.currFormId);
            if(bool){
                var formValues = FORM.getFormDataMapping(values.currFormId);
                formValues.uuid = _this.value.uuid;
                formValues.chouseType = values.currRadioId;
                
                SERVER.call(
						{
							component:"com.sunsheen.hkbp.di.config.insertData",
							method:"main",
							data:formValues,
							callBack:function(ret1){
								// 调用该构件弹出警告信息提示框 
								MSG.alert(
									"新增成功"
								);
							}
						}
					);

            }else{
                MSG.alert("必填项不能为空！");
            }
        }else{
            MSG.tip("请选择数据接入类型填写数据接入配置信息！");
        }
    }
    ,
    //生成指定长度的随机字符串
    getUUID: function (len) {
        len = len || 32;
        var $chars = 'qwertyuiopasdfghjklzxcvbnmQWERTYUIOPASDFGHJKLZXCVBNM0123456789';    /****默认去掉了容易混淆的字符oOLl,9gq,Vv,Uu,I1****/
        var maxPos = $chars.length;
        var pwd = '';
        for (i = 0; i < len; i++) {
            pwd += $chars.charAt(Math.floor(Math.random() * maxPos));
        }
        return pwd;
    }
    ,
    //获得当前时间
    getNewDate: function () {
        return  (new Date()).Format("yyyy-MM-dd HH:mm:ss");
    }
    ,
    //刷新
    refresh:function(){
    	TOPBAR.refresh();
    }
    ,
    //弹出字段映射框
    doMapping: function () {
    	var _this = this,values = _this.value;
        var formValues = FORM.getFormDataMapping("formJHEx");
        if( formValues.dataclassname && formValues.datasetid){
        	values.toYinSheData = {};                           //传递到映射页面的参数
            values.toYinSheData['connect_method'] = values.inYinSheData['connect_method'];
            values.toYinSheData['db_username'] = values.inYinSheData['db_username'];
            values.toYinSheData['db_password'] = values.inYinSheData['db_password'];
            values.toYinSheData['db_server_port'] = values.inYinSheData['db_server_port'];
            values.toYinSheData['database_type'] = values.inYinSheData['database_type'];
            values.toYinSheData['db_server_ip'] = values.inYinSheData['db_server_ip'];
            values.toYinSheData['database_name'] = values.inYinSheData['database_name'];
            values.toYinSheData['dbTableId'] = values.inYinSheData['dbTableId'];
            values.toYinSheData['database_driver'] = values.inYinSheData['database_driver'];
            values.toYinSheData['id'] = values.inYinSheData['id'];
            values.toYinSheData['config_id'] = values.config_id;
            values.toYinSheData['classId'] = formValues.datasetid;
            DIALOG.show({
                url:"DI/DIConfig/DataAccConfigCommon/doFieldMapping.xhtml",
                width:1060,
                height:700,
                title:"字段映射",
                data:values.toYinSheData,
                callBack:function(ret){

                }
            })
        }else{
            MSG.tip("资料集和数据表名不能为空！");
        }
    },
   // 制作配置信息表单元素的状态
    formDB:{
        //设置cimis配置表单的是否接入文件
        isAccFlie: function () {
            var  isAccFlie = FORM.getFormValue("is_contain_file");
            var bool = (isAccFlie == "Y")?false:true;
            FORM.setFieldDisabled("file_fileds",bool);
            FORM.setFieldDisabled("passwd",bool);
            FORM.setFieldDisabled("username",bool);
            if(bool){
            	FORM.setFormValue("file_fileds","");
            	FORM.setFormValue("passwd","");
            	FORM.setFormValue("username","");
            }
        }
        ,
        //设置增量获取的是否禁用
        isGetIncre:function(){
            var  isGetIncre = FORM.getFormValue("incremental");
            var bool = (isGetIncre == "Y")?false:true;
            FORM.setFieldDisabled("incremental_field",bool);
            if(bool){
            	FORM.setFormValue("incremental_field","");
            }
        },
        //添加时间下拉列表的值
        doAddTimeValue: function () {
            var currYear = (new Date()).getFullYear(),yearLen = dataconfigdb.value.oracleYearLen;
            var yearArr = [];

            for(var n = 0 ; n < yearLen;n++){
                var obj = {
                    code:(Number(currYear) - n).toString(),   //下拉列表不能加数字类型
                    text:(Number(currYear) - n).toString(),
            }
                yearArr.push(obj);
            }
            //dataconfigdb.addDropDownData("selectiUFR",yearArr);
        },
        //接入规则切换
        changeRule: function () {
            var  rules = FORM.getFormValue("acc_rule");
            if(rules == '2'){
                FORM.setFieldDisabled("selectbZZW",true);FORM.setFormValue("selectbZZW","");
                FORM.setFieldDisabled("selectkrkl",true);FORM.setFormValue("selectkrkl","2");
                FORM.setFieldDisabled("selectXYDw",true);FORM.setFormValue("selectXYDw","");
                FORM.setFieldDisabled("select8oaL",true);FORM.setFormValue("select8oaL","2");
                FORM.setFieldDisabled("selectILJa",true);FORM.setFormValue("selectILJa","");
                $$("buttoneyAl").disable();
            }else{
                FORM.setFieldDisabled("selectbZZW",false);
                FORM.setFieldDisabled("selectkrkl",false);
                //FORM.setFieldDisabled("selectXYDw",false);
                FORM.setFieldDisabled("select8oaL",false);
                //FORM.setFieldDisabled("selectILJa",false);
                $$("buttoneyAl").enable();
                dataconfigdb.formDB.initDrapTableData(dataconfigdb.retdata.connectionid)

            }
        }
        ,
        //设置初始化值
        setInitData: function () {
            var initData = DIALOG.getParameter();
            dataconfigdb.value.config_id=initData.in_config_id;
            //配置id
            FORM.setFormValue("config_id",initData.in_config_id);
            //配置名称
            FORM.setFormValue("in_db_config_name",initData.in_db_config_name);
            //资料集名称
            FORM.setFormValue("dataclassname",initData.dataclassname);
            console.info(initData)

            SERVER.getList$({
                sqlid:"TaskMgr.taskDBConfigById",
                data:{config_id:initData.in_config_id},
                callBack: function (ret) {

                    var retdata = BASE.convertMapToJson(ret[0]);
                    console.info(retdata)
                    dataconfigdb.retdata = retdata;
                    FORM.setFieldDisabled("in_db_config_name",true);
                    FORM.setFieldDisabled("dataclassname",true);
                    
                    
                    //配置名
                    //FORM.setFormValue("in_db_config_name",retdata.in_db_config_name);
                    //资料集id
                    FORM.setFormValue("datasetid",retdata.dataclassid);
                    //资料集名称
                    FORM.setFormValue("dataclassname",retdata.dataclassname);
                    //初始化源数据库名及id
                    FORM.setFormValue("source_table_id",retdata.source_connect_id);
                    //
                    
                    dataconfigdb.nowData.source_table_name = retdata.source_table_name;
                    console.log("..."+dataconfigdb.nowData.source_table_name);
                    //初始化数据表下拉值
                    dataconfigdb.formDB.changeDBType();
                    //dataconfigdb.formDB.initDrapTableData(retdata.source_connect_id);
                    //设置表名
                    
                    //FORM.setFormValue("source_table_name",retdata.source_table_name);
                    //初始化增量获取下拉值
                    if(retdata.incremental == "N"){
                    	FORM.setFormValue("incremental",retdata.incremental);
                        FORM.setFieldDisabled("incremental_type",true);
                        FORM.setFieldDisabled("incremental_field",true);
                    }else{
                    	FORM.setFormValue("incremental",retdata.incremental);
                        FORM.setFieldDisabled("incremental_type",false);
                        FORM.setFieldDisabled("incremental_field",false);
                        //初始化增量类型下拉值
                        FORM.setFormValue("incremental_type",retdata.incremental_type);
                        //初始化增量字段下拉值
                        FORM.setFormValue("incremental_field",retdata.incremental_field);
                    }
                    
                    //初始化重复数据策略下拉值
                    //FORM.setFormValue("repetition_strategy",retdata.repetition_strategy);
                  	//初始化是否解析下拉值
                    //FORM.setFormValue("is_analysis",retdata.is_analysis);
                    //初始化是否接入文件下拉值
                    //if(retdata.is_contain_file == "N"){
                    //	FORM.setFormValue("is_contain_file",retdata.is_contain_file);
                    //    FORM.setFieldDisabled("file_fileds",true);
                    //}else{
                    //	FORM.setFormValue("is_contain_file",retdata.is_contain_file);
                    //	FORM.setFormValue("file_fileds",retdata.file_fileds);
                    //	FORM.setFormValue("username",retdata.username);
                    //	FORM.setFormValue("passwd",retdata.passwd);
                    //    FORM.setFieldDisabled("file_fileds",false);
                    //}
                    //备注
                    FORM.setFormValue("descr",retdata.descr);
                }
            })
            //添加表格数据
        }
        ,
        //初始化数据表下拉列表值并赋值
        initDrapTableData: function (dbtypeid) {
            SERVER.getList$({
                sqlid:'DBConnect.dbConnetDetailById',
                data: {id:dbtypeid},
                callBack: function (ret) {
                    var json = BASE.convertMapToJson(ret[0]);
                    dataconfigdb.value.inYinSheData = json;
                    SERVER.call(
                        {
                            component:"com.sunsheen.hearken.common.commondb.CommonDBUtils",
                            method:"getFields",
                            data:[json],
                            callBack: function (ret) {
                                var data = [];
                                for(var i = 0,l = ret.length; i < l;i++){
                                    data.push(BASE.convertMapToJson(ret[i]) );
                                }
                                dataconfigdb.addDropDownData("source_table_name",data);
                            }
                        }
                    );
                }
            })
        }
        ,
        //初始化文件路径字段和增量规则
        initDrapFieldData: function (dbId,tableId) {
            //var dbId = FORM.getFormValue("selectVflg"); //数据库id
            dataconfigdb.value.dbTableId = tableId; //FORM.getFormValue("filterFieldMKjW");  //数据表ID 放在全局，下面的回调函数中才能使用该函数
            SERVER.getList$({
                sqlid:'DBConnect.dbConnetDetailById',
                data: {id:dbId},
                callBack: function (ret) {
                    var json = BASE.convertMapToJson(ret[0]);

                    json['dbTableId'] = dataconfigdb.value.dbTableId;

                    dataconfigdb.value.inYinSheData = json;

                    SERVER.call(
                        {
                            component:"com.sunsheen.hearken.common.commondb.CommonDBUtils",
                            method:"getDatas",
                            data:json,
                            callBack: function (ret) {
                                //console.log(ret);
                                dataconfigdb.value.resultInfo = [];
                                var  resultInfo = BASE.convertMapToJson(ret[0])['resultInfo'];
                                //console.log(resultInfo);
                                for(var t = 0 ; t < resultInfo.length;t++){
                                    dataconfigdb.value.resultInfo.push(BASE.convertMapToJson(resultInfo[t]));
                                }

                                ///console.log(dataconfig.value.resultInfo);

                                var data = BASE.convertMapToJson(ret[0]);

                                var dropdata = [];		var dropdata2 = [];
                                var datatypes = dataconfigdb.value.dataType;

                                var dataBaseType = dataconfigdb.value.inYinSheData.type;      //得到数据库的类型，避免下拉中的字段重复
                               //console.log(dataBaseType);

                                for(var n = 0 ; n < data.resultInfo.length;n++){
                                    var retInfo = BASE.convertMapToJson(data.resultInfo[n]);
                                    var getdataType = retInfo['datatype'];             //得到源数据表库的数据表的字段类型

                                    for( var i in datatypes){
                                        var getDataBaseType = datatypes[i]['type'];
                                        if(getDataBaseType == dataBaseType){           //进行数据库类型的判断
                                            var charArr = datatypes[i]['char'];
                                            for(var i = 0 ; i < charArr.length;i++){
                                                if(charArr[i].toLowerCase() == getdataType.toLowerCase() && retInfo['ispk'] != "01"){
                                                    var datas = {
                                                        code:retInfo['name_item'],
                                                        text:retInfo['name_item'],
                                                    };
                                                    dropdata.push(datas);
                                                }
                                            }
                                        }
                                    }
                                }
                                for(var m = 0 ; m < data.resultInfo.length;m++){
                                    var retInfo = BASE.convertMapToJson(data.resultInfo[m]);
                                    //console.log(retInfo['datatype'])
                                    var getdataType = retInfo['datatype'];
                                    for( var b in datatypes){
                                        var getDataBaseType2 = datatypes[b]['type'];
                                        if(getDataBaseType2 == dataBaseType ){
                                            var charArrNum = datatypes[b]['number'];
                                            var charArrDate = datatypes[b]['date'];
                                            for(var i = 0 ; i < charArrNum.length;i++){
                                                if(charArrNum[i].toLowerCase() == getdataType.toLowerCase()){
                                                    var datas = {
                                                        code:retInfo['name_item']+'('+retInfo['datatype']+')',
                                                        text:retInfo['name_item'],
                                                    };
                                                    dropdata2.push(datas);
                                                }
                                            }
                                            for(var l = 0 ; l < charArrDate.length;l++){
                                                if(charArrDate[l].toLowerCase() == getdataType.toLowerCase()){
                                                    var datas = {
                                                        code:retInfo['name_item']+'('+retInfo['datatype']+')',
                                                        text:retInfo['name_item'],
                                                    };
                                                    dropdata2.push(datas);
                                                }
                                            }
                                        }
                                    }
                                }

                                dataconfigdb.addDropDownData("file_fileds",dropdata); //添加文件路径字段数据源值
                                FORM.setFormValue("file_fileds",dataconfigdb.retdata['file_fileds']);              //在下拉列表值加载完后才能进行值添加
                                //FORM.setFormValue("selectILJa",dataconfigdb.retdata['incremental_rule']);
                            }
                        }
                    );
                }
            })
        },
        changeDBType: function () {
            var dbtypeid = FORM.getFormValue("source_table_id"); //得到数据库连接id
            FORM.setFormValue("source_table_name","");
            dataconfigdb.formDB.initDrapTableData(dbtypeid);
        },
        //切换数据表加载字段和增量规则
        changeDataTable: function () {
            var dbtypeid = FORM.getFormValue("source_table_id"); //得到数据库连接id
            var tableId = FORM.getFormValue("source_table_name");
            dataconfigdb.formDB.initDrapFieldData(dbtypeid,tableId);
        },
        //选择资料集
        doShowClassPanel: function () {
            DIALOG.show({
                url:"RS/RSCommon/ServiceCommon/chooseDataSet.xhtml",
                width:800,
                height:600,
                title:"资料集选择",
                data:{isYes:"no"},
                callBack:function(ret){
                    FORM.setFormValue("dataclassname",ret.dataclassname);
                    FORM.setFormValue("datasetid",ret.comrescatalogid);
                }
            })
        },
        doSaveData:function(){
            var bool = FORM.valid("formJHEx");
            if(bool){
                var formDatas = FORM.getFormDataMapping("formJHEx");
                //console.log(formDatas);
                ( formDatas['is_contain_file'] == "N" ) && (formDatas['file_fileds'] = "");
                ( formDatas['incremental'] == "N" ) && (formDatas['incremental_field'] = "");

                SERVER.call(
                    {
                        component:"com.sunsheen.hkbp.di.config.DBConfigMgr",
                        method:"updatedb",
                        data:formDatas,
                        callBack:function(ret){
                            MSG.tip(ret.get("retmsg"));
                            dataconfigdb.close();
                        }
                    }
                );

            }else{MSG.tip("必填项不能为空！")}

        }
    }
    ,
    //向下拉列表中添加值
    addDropDownData:function(dropid,data){
        var selectInfo = JFUI.getCmp(dropid);
        var store=new JFUI.data.SimpleStore({
            fields: [{
                name: 'code',
                mapping: 'code'
            },{
                name: 'text',
                mapping: 'text'
            }],
            data:data
        });
        selectInfo.bindStore(store,false);
    },

    close: function () {
        DIALOG.close();
    }
}


Date.prototype.Format = function (fmt) { //author: meizz
    var o = {
        "M+": this.getMonth() + 1, //月份
        "d+": this.getDate(), //日
        "H+": this.getHours(), //小时
        "m+": this.getMinutes(), //分
        "s+": this.getSeconds(), //秒
        "q+": Math.floor((this.getMonth() + 3) / 3), //季度
        "S": this.getMilliseconds() //毫秒
    };
    if (/(y+)/.test(fmt)) fmt = fmt.replace(RegExp.$1, (this.getFullYear() + "").substr(4 - RegExp.$1.length));
    for (var k in o)
        if (new RegExp("(" + k + ")").test(fmt)) fmt = fmt.replace(RegExp.$1, (RegExp.$1.length == 1) ? (o[k]) : (("00" + o[k]).substr(("" + o[k]).length)));
    return fmt;
}



