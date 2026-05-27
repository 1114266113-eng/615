//得到单选按钮的id值，再与form表进行比较，若表单的后半部分和单选按钮的后半部门相同，即不禁用
//$import("Common/CommonLog/Common_CommonLog_LogControl.js");

var dataconfig ={
    value:{
        formIdArr:[],
        radioIdArr:[],
        currRadioId:"",
        state:0,
        posNum:0,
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
        var _this = this,values = _this.value;
        //得到表单的id名 ， 由于平台的原因得到id较麻烦点
        var formLen = document.getElementsByTagName("form").length;
        for(var n = 0 ; n< formLen ; n++){
            var formId = (document.getElementsByTagName("form")[n].parentNode.parentNode.parentNode).id;
            _this.value.formIdArr.push(formId);
            FORM.setDisabled(_this.value.formIdArr[n],true);
        }
        //得到单选按钮的id
        var radioLen = document.getElementsByName("access").length;
        for(var i = 0 ; i<radioLen ;i++){
            values.radioIdArr.push(document.getElementsByName("access")[i].id);
        }
        $$("fieldMapping").disable();
        //调用 + 的函数 处理数据库连接方式
        _this.addDBConnect();
        _this.formDB.doAddTimeValue();
        _this.seturl();                     //键盘弹起事件 ， 输入服务器地址时，自动拼装url 路径

    },

    checkRadio:function(e){
        var _this = this,values = _this.value;
        _this.value.uuid=dataconfig.getUUID(32);
        
        if(values.currRadioId != e.id){
            values.currRadioId = e.id;                                                    //得到当前的单选按钮
            values.state = 0;
        }
        values.posNum = values.radioIdArr.indexOf(values.currRadioId);              //得到单选按钮的角标值，即定位
        values.currFormId = values.formIdArr[values.posNum];                        //得到当前的表单按钮
         _this.setAllFromDis();

        if(values.state == 0){ 
            _this.setRadioState(values.currRadioId,true);
            FORM.setDisabled(values.currFormId,false);
            if( values.currRadioId ==  "radioDB"){                  //表单元素禁用状态
                $$("fieldMapping").enable();    //处理映射按钮
                $$("file_fileds").disable();
                $$("username").disable();
                $$("passwd").disable();
                FORM.setFormValue("incremental","Y");
            }else if( values.currRadioId ==  "radioFTP" ){
                $$("ftp_sub_directory_filename_rule").disable();
            }else if( values.currRadioId ==  "radioNet" ){
                $$("net_sub_directory_filename_rule").disable();
            }
            values.state = 1;
        }else{
            _this.setRadioState(values.currRadioId,false);
            if( values.currRadioId ==  "radioDB"){
                $$("fieldMapping").disable();
            }
            values.currRadioId = "";
            values.currFormId = "";
            values.state = 0;
        }
    },
    //设置全部的表单为禁用
    setAllFromDis:function(){
        var _this = this,values = _this.value;
        for(var l = 0;l<values.formIdArr.length;l++){
            FORM.setDisabled(values.formIdArr[l],true);
            //FORM.reset(values.formIdArr[l]);                  //不重置表单值
        }
    }
    ,
    //设置全部按钮的状态
    setAllRadioDis: function () {
        var _this = this,values = _this.value;
        for(var l = 0;l<values.radioIdArr.length;l++){
            _this.setRadioState(values.radioIdArr[l],false);
        }
    }
    ,
    //设置单选按钮的状态
    setRadioState:function(radioId,bool){
        document.getElementById(radioId).checked = bool;
    }
    ,
    //取消接入数据填写
    cancel:function(){
        DIALOG.close();
        /*var _this = this,values = _this.value;
        if(values.currFormId !=""){
            _this.setAllRadioDis();     //设置单选按钮的状态
            _this.setAllFromDis();      //全部表单禁用 - 以及全部表单清空
            values.currRadioId = "";
            values.currFormId = "";
        }else{
            MSG.tip("没有要取消的数据！")
        }*/
    }
    ,
    cancelRedioState: function () {
        var _this = this,values = _this.value;
        _this.setAllRadioDis();     //设置单选按钮的状态
        _this.setAllFromDis();      //全部表单禁用 - 以及全部表单清空
        values.currRadioId = "";
        values.currFormId = "";
    }

    ,
    //添加数据库连接
    addDBConnect:function() {
        document.getElementById("label7Sub").onclick = function () {
            DIALOG.show({
                url:"Common/CommonDB/DatabaseManage.xhtml",
                height:500,
                width:900,
                title:"数据库连接配置",
                callBack: function (data) {
                	COMBO.reload("source_table_id","./data/ComboData.svt?sqlid=DBConnect.dbList");
                }
            })
        }
    }
    ,
    //清空表单的值
    resetFormData: function (formId) {
        FORM.reset(formId);
    }
    ,

    fieldMapping:function(){
    	var  _this= this,values = this.value;
    	var formValues = FORM.getFormDataMapping(values.currFormId);
    	if( formValues.source_table_name && formValues.datasetid){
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
            values.toYinSheData['config_id'] = _this.value.uuid;
            values.toYinSheData['classId'] = formValues.datasetid;

            DIALOG.show({
        		url:"DI/DIConfig/DataAccConfigCommon/doFieldMapping.xhtml",
        		width:1000,
        		height:700,
        		title:"字段映射",
        		data:values.toYinSheData,
        		callBack:function(ret){
                    /*console.log(ret);
                    if((ret.isSuccess).toString() == "1"){
                        $$("buttoneyAl").disable();
                    }*/
                }
        	})
    	}else{
            if(dataconfig.value.currRadioId == 'radioDB'){
                MSG.alert("资料集和数据表名不能为空！");
            }
    	}
    }
    ,
    //保存数据
    savedata:function(){
        var _this = this,values = _this.value;
        if(values.currRadioId !=""){
            var bool = FORM.valid(values.currFormId);
            if(bool){
                _this.value.curFormValues = FORM.getFormDataMapping(values.currFormId);
                _this.value.curFormValues.uuid = _this.value.uuid;                             //配置文件的id
                //_this.value.curFormValues.userid = userid;                                      //添加当前用户id
                //_this.value.curFormValues.chouseType = values.currRadioId;                     /选择的接入类型

                //console.log( _this.value.curFormValues ) ;

                if(values.currRadioId == "radioDB"){             //判断是否是数据库接入，是数据库接入需要进行字段映射判断
                    SERVER.getList$({
                        sqlid:"DBMapping.dbMappingData",
                        data:{intaskid:_this.value.curFormValues.uuid},
                        callBack: function (ret) {                                  //判断该任务ID下的字段映射是否存在 但是也需要进行该条数据的存储
                            dataconfig.value.curFormValues.MappingLen = ret.length;   //得到字段映射的长度
                            SERVER.call(
                                {
                                    component:"com.sunsheen.hkbp.di.config.DBConfigMgr",
                                    method:"insertdb",
                                    data:dataconfig.value.curFormValues,
                                    callBack:function(ret){
                                        //console.log(dataconfig.value.curFormValues.MappingLen);
                                        if(ret.get("retcode") == "200"){
                                            dataconfig.cancelRedioState();
                                            MSG.tip(ret.get("retmsg"));
                                            DIALOG.close();
                                            
                                        }else{
                                            MSG.alert(ret.get("retmsg"));
                                        }
                                    }
                                }
                            );
                        }
                    })
                }else if(values.currRadioId == "radioFTP"){

                    SERVER.call({
                            component:"com.sunsheen.hkbp.di.config.FTPConfigMgr",
                            method:"insertftp",
                            data:_this.value.curFormValues,
                            callBack:function(ret){
                            	if(ret.get("retcode") == "200"){
                                    dataconfig.cancelRedioState();
                                    MSG.tip(ret.get("retmsg"));
                                    DIALOG.close();
                                    
                                }else{
                                    MSG.alert(ret.get("retmsg"));
                                }
                            }
                        });
                }else if(values.currRadioId == "radioNet"){
                    SERVER.call({
                        component:"com.sunsheen.hkbp.di.config.NetConfigMgr",
                        method:"insertnet",
                        data:_this.value.curFormValues,
                        callBack:function(ret){
                            MSG.alert(ret.get("retmsg"));
                            dataconfig.cancelRedioState();
                        }
                    });
                }/*else if(values.currRadioId == "radioRept"){

                    SERVER.call({
                        component:"com.sunsheen.hkbp.di.dataaccconfig.db.Http",
                        method:"inserthttp",
                        data:_this.value.curFormValues,
                        callBack:function(ret){
                            MSG.alert(ret.get("retmsg"));
                            dataconfig.cancelRedioState();
                        }
                    });
                }*/
            }else{
                MSG.alert("必填项不能为空！");
            }
        }else{
            MSG.tip("请选择数据接入类型填写数据接入配置信息！");
        }
    }
    ,
    //处理数据
    doSetDatas: function (formValues) {
        var _this = this,values = _this.value;
        var data = {};
        //共同的值
        data.state = "10";
        data.creation_date = _this.getNewDate();            //获得当前时间
        //不同的值
        if(values.currRadioId == "radioDB"){
            /*data.method = "bd";
            data.intaskconfigid = _this.getUUID();              //随机32位的长度字符串
            data.taskconfigname  =  formValues["textfieldoVcr"];   //配置名称
            data.dataclassname = formValues["broswerJMkO"];         //资料集的名称
            data.dataclassid = formValues["datasetid"];             //资料集的id
*/
        }else if(values.currRadioId = "radioFTP"){
            //data.method = "ftp";
            
            
        }else if(values.currRadioId = "radioNet"){
            //data.method = "net";
        }else if(values.currRadioId = "radioRept"){
            //data.method = "http";
        }
        return data;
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

   // 制作配置信息表单元素的状态
    formDB:{
        //设置cimis配置表单的是否接入文件
        isAccFlie: function () {
            var  isAccFlie = FORM.getFormValue("is_contain_file");
            var bool = (isAccFlie == "Y")?false:true;
            FORM.setFieldDisabled("file_fileds",bool);
            FORM.setFieldDisabled("username",bool);
            FORM.setFieldDisabled("passwd",bool);
        }
        ,
        //设置增量获取的是否禁用
        isGetIncre:function(){
            var  isGetIncre = FORM.getFormValue("incremental");
            var bool = (isGetIncre == "Y")?false:true;
            FORM.setFieldDisabled("incremental_type",bool);
            FORM.setFieldDisabled("incremental_field",bool);
        },
        //更换规则时触发禁用其他输入框
        changeRule: function () {
            /*var  rules = FORM.getFormValue("acc_rule");
            if(rules == '2' || rules == '3' || rules == '4'){
                FORM.setFieldDisabled("filterFieldMKjW",true);FORM.setFormValue("filterFieldMKjW","");
                FORM.setFieldDisabled("selectNGWT",true);FORM.setFormValue("selectNGWT","2");
                FORM.setFieldDisabled("db_6",true);FORM.setFormValue("db_6","");
                FORM.setFieldDisabled("selectbXax",true);FORM.setFormValue("selectbXax","2");
                FORM.setFieldDisabled("selectojK2",true);FORM.setFormValue("selectojK2","");
                $$("buttoneyAl").disable();
            }else{
                FORM.setFieldDisabled("filterFieldMKjW",false);
                FORM.setFieldDisabled("selectNGWT",false);
                FORM.setFieldDisabled("db_6",false);
                FORM.setFieldDisabled("selectbXax",false);
                FORM.setFieldDisabled("selectojK2",false);
                $$("buttoneyAl").enable();
            }*/
        }
        ,
        //添加时间下拉列表的值
        doAddTimeValue: function () {
            var currYear = (new Date()).getFullYear(),yearLen = dataconfig.value.oracleYearLen;
            var yearArr = [];

            for(var n = 0 ; n < yearLen;n++){
                var obj = {
                    code:(Number(currYear) - n).toString(),   //下拉列表不能加数字类型
                    text:(Number(currYear) - n).toString(),
            }
                yearArr.push(obj);
            }
            //console.log(yearArr);

            //dataconfig.addDropDownData("selectTime",yearArr);
        }
        ,
        changeDBType: function () {
            var dbtypeid = FORM.getFormValue("source_table_id");
            
            //得到数据库连接信息
            SERVER.getList$({
                sqlid:'DBConnect.dbConnetDetailById',
                data: {id:dbtypeid},
                callBack: function (ret) {
                    var json = BASE.convertMapToJson(ret[0]);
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
                                dataconfig.addDropDownData("source_table_name",data);

                            }
                        }
                    );
                }
            })
        },
        changeDataTable: function () {
            var dbId = FORM.getFormValue("source_table_id");
            dataconfig.value.dbTableId = FORM.getFormValue("source_table_name");  //放在全局，下面的回调函数中才能使用该函数
            SERVER.getList$({
                sqlid:'DBConnect.dbConnetDetailById',
                data: {id:dbId},
                callBack: function (ret) {
                    var json = BASE.convertMapToJson(ret[0]);

                    json['dbTableId'] = dataconfig.value.dbTableId;
                    
                    dataconfig.value.inYinSheData = json;
                    SERVER.call(
                        {
                            component:"com.sunsheen.hearken.common.commondb.CommonDBUtils",
                            method:"getDatas",
                            data:json,
                            callBack: function (ret) {
                              //console.log(ret);
                            	dataconfig.value.resultInfo = [];
                            	var  resultInfo = BASE.convertMapToJson(ret[0])['resultInfo'];
                            	//console.log(resultInfo);
                            	for(var t = 0 ; t < resultInfo.length;t++){
                            		dataconfig.value.resultInfo.push(BASE.convertMapToJson(resultInfo[t]));
                            	}
                            	 

											                            	// /console.log(dataconfig.value.resultInfo);
                            	
                                var data = BASE.convertMapToJson(ret[0]);

                                var dropdata = [];		var dropdata2 = [];
                                var datatypes = dataconfig.value.dataType;

                                var dataBaseType = dataconfig.value.inYinSheData.type;      //得到数据库的类型，避免下拉中的字段重复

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
                                         //console.log(charArr);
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
                                FORM.setFormValue("db_6","");               //设置文件路径字段为空
                                FORM.setFormValue("selectojK2","");
                               dataconfig.addDropDownData("db_6",dropdata); //添加文件路径字段数据源值
                               dataconfig.addDropDownData("selectojK2",dropdata2);
                            }
                        }
                    );
                }
            })
        }
    },

    formFTP:{
        isAccFile: function () {
            var  isAccFlie = FORM.getFormValue("ftp_is_contain_sub_directory");
            var bool = (isAccFlie == "Y")?false:true;
            FORM.setFieldDisabled("ftp_sub_directory_filename_rule",bool);
        }
    }
    ,
    formNet:{
        isAccFile: function () {
            var  isAccFlie = FORM.getFormValue("net_is_contain_sub_directory");
            var bool = (isAccFlie == "Y")?false:true;
            FORM.setFieldDisabled("net_sub_directory_filename_rule",bool);
        }
        ,
        showRule:function(){
            DIALOG.show(
                {
                    url:"DI/DataAccConfig/DataAccConfigCommon/fileNameRule.xhtml",
                    window:window,
                    width:800,
                    height:600,
                    iconCls:"ctrl_add_png",
                    title:"选择文件格式",
                    data:{},
                    maximizable:true,
                    minimizable:true,
                    callBack:function(ret1){
                        FORM.setFormValue("textfieldQpSf",ret1);
                    }
                }
            );
        }
       ,
        showRule2:function(){
            DIALOG.show(
                {
                    url:"DI/DataAccConfig/DataAccConfigCommon/fileNameRule.xhtml",
                    window:window,
                    width:800,
                    height:600,
                    iconCls:"ctrl_add_png",
                    title:"选择文件格式",
                    data:{},
                    maximizable:true,
                    minimizable:true,
                    callBack:function(ret1){
                        FORM.setFormValue("textfieldW8SS",ret1);
                    }
                }
            );
        }
    }
    ,
    formHttp:{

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
    seturl:function(){
    	document.getElementById("ftp_server_ip").onkeyup = function(){
    		var url = FORM.getFormValue("ftp_server_ip");
            var filepath = FORM.getFormValue("ftp_file_path");
    		FORM.setFormValue("ftp_url","ftp://"+url+"/"+filepath)
    	}
    	document.getElementById("ftp_file_path").onkeyup = function(){
    		var url = FORM.getFormValue("ftp_server_ip");
    		var filepath = FORM.getFormValue("ftp_file_path");
    		FORM.setFormValue("ftp_url","ftp://"+url+"/"+filepath)
    	}

        document.getElementById("net_server_ip").onkeyup = function(){
            var  filepath= FORM.getFormValue("net_file_path");
            var  url = FORM.getFormValue("net_server_ip");
            FORM.setFormValue("net_url",url+"/"+filepath)
        }
        document.getElementById("net_file_path").onkeyup = function(){
            var url = FORM.getFormValue("net_server_ip");
            var filepath = FORM.getFormValue("net_file_path");
            FORM.setFormValue("net_url",url+"/"+filepath)
        }
		return;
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



