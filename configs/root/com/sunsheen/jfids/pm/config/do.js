/**
 * 流程颜色配置界面
 */
ProcessConfig = JFUI.extend(JFUI.Panel, 
{
    constructor : function (config)
    {
        JFUI.applyIf(this, config);
        this.initUIComponents();
      
        ProcessConfig.superclass.constructor.call(this, 
        {
            id : "ProcessConfig", iconCls : "menu-instance",border:false, region : "center", layout : "form",tbar : this.topbar,frame:false,
            items : [this.pathConfig,  this.dateConfig ,this.colorConfig,this.mailConfig],bodyStyle :'overflow-x:hidden;overflow-y:scroll',
            listeners:{
                'render':this.initData,
                scope:this
              }
        });
    },
   
    initUIComponents : function ()
    {
    	 //工具按钮组
    	 this.topbar = new JFUI.Toolbar(
	        {   
	           
	            items : [ 
	            {
	               id:"save", iconCls : "ctrl_disk_png", text : "保存", xtype : "button", scope : this, handler : this.saveConfig
	            },
	            {
	               id:"reset", iconCls : "arrow_arrow_refresh_png", text : "复位", xtype : "button", scope : this, handler : this.reset
	            }
	            ]
	        });
    	 
    	 //邮箱设置
		 this.mailConfig = new JFUI.form.FieldSet(
	        {
	            title : "邮箱配置",  labelWidth : 160, checkboxToggle:false, region : "center",autoHeight : true, collapsed : false, collapsible : true,frame:false,
	            layout:'formtable',xtype:'form',layoutConfig : {columns:1,formWidth:'100%'},id:'mailConfig',
	    		items:[
                        {xtype:'textfield', fieldLabel:'邮箱服务器地址',id:'mail.smtp.host',border:false,allowBlank:false,msgTarget :'under',width:'140'},
                        {xtype:'numberfield', fieldLabel:'服务器端口号',id:'mail.smtp.port', border:false,allowBlank:false,msgTarget :'under',width:'140'},
                        {xtype:'combo', fieldLabel:'是否身份认证',id:'mail.smtp.auth', border:false,displayField:'text',width:"140",editable:false,
						mode: "local",value:true,triggerAction:"all",
						store: new JFUI.data.SimpleStore({  
                        fields: ["text"],  
                        data: [[false], [true]]  
                        })},
						{xtype:'textfield', fieldLabel:'用户名',id:'mail.username',border:false,allowBlank:false,msgTarget :'under',width:'140'},
						{xtype:'textfield', fieldLabel:'密码',id:'mail.password',border:false,allowBlank:false,msgTarget :'under',inputType:"password",width:'140'},
						{xtype:'textfield', fieldLabel:'发送者地址',id:'mail.fromaddress',border:false,allowBlank:false,msgTarget :'under',width:'140'}
	    		      ]
	        });
    	//颜色设置
		 this.colorConfig = new JFUI.form.FieldSet(
				 
	        {
	            title : "颜色配置",  labelWidth : 160, checkboxToggle:false, region : "center",autoHeight : true, collapsed : false, collapsible : true,frame:false,
                layout:'formtable',xtype:'form',id:'colorConfig'
            	,items:[
            	        //作业颜色配置项开始
								{
								  	
								 	 columnWidth:.51,
								 	 layout:'form',
								 	 border:true,
								 	
								    labelSeparator:'：',    			            
								
									 items:[{
										 xtype:'textfield',
										 id:'color_jobInit',
										 layout:'form',
										 //columnWidth:.3,
										 fieldLabel:'[作业]未运行',
										 selectOnFocus:true,		    						    				 
										readonly:true,
										 border:false
									 }]
								},{	 columnWidth:.51,
								 	 layout:'form',	    			 
									 border:false,
									  labelSeparator:'：',   
									 items:[{
										 xtype:'textfield',
										 id:'color_jobPend',
										 layout:'form',
										 fieldLabel:'[作业]排队中',
										 readonly:true,		    				
										 border:false
									 }]
								},{	 columnWidth:.5,
								 	 layout:'form',	    			 
									 border:false,
									  labelSeparator:'：',   
									 items:[{
										 xtype:'textfield',
										 layout:'form',
										 id:'color_jobRun',
										 fieldLabel:'[作业]运行中',
										 readonly:true,		    				
										 border:false
									 }]
								},{	 columnWidth:.51,
								 	 layout:'form',	    			 
									 border:false,
									  labelSeparator:'：',   
									 items:[{
										 xtype:'textfield',
										 layout:'form',
										 id:'color_jobRunSuspend',
										 fieldLabel:'[作业]暂停中',
										 readonly:true,		    				
										 border:false
									 }]
								},{	 columnWidth:.51,
								 	 layout:'form',	    			 
									 border:false,
									  labelSeparator:'：',   
									 items:[{
										 xtype:'textfield',
										 layout:'form',
										 id:'color_jobEnd',
										 fieldLabel:'[作业]正常结束',
										 readonly:true,		    				
										 border:false
									 }]
								},{	 columnWidth:.5,
								 	 layout:'form',	    			 
									 border:false,
									 labelSeparator:'：',   
									 items:[{
										 xtype:'textfield',
										 layout:'form',
										 id:'color_jobEndError',
										 fieldLabel:'[作业]异常结束',
										 readonly:true,		    				
										 border:false
									 }]
								}
            	        //作业颜色配置项结束
            	                ,
								//作业流实例颜色配置开始
            	                {
					        	  	 columnWidth:.51,
					        	  	 layout:'form',	    			 
					    			 border:false,
					    			 labelSeparator:'：',   
					    			 items:[{
					    				 xtype:'textfield',
					    				 layout:'form',
					    				 id:'color_processInit',
					    				 fieldLabel:'[作业流]未触发',
					    				 readonly:true,		    				
					    				 style:'margin-left:30px',
					    				 border:false
					    			 }]
			    			        },
								{
					        	  	 columnWidth:.51,
					        	  	 layout:'form',	    			 
					    			 border:false,
					    			 labelSeparator:'：',   
					    			 items:[{
					    				 xtype:'textfield',
					    				 layout:'form',
					    				 id:'color_processRun',
					    				 fieldLabel:'[作业流]正常运行',
					    				 readonly:true,		    				
					    				 style:'margin-left:30px',
					    				 border:false
					    			 }]
			    			        },{
					        	  	 columnWidth:.51,
					        	  	 layout:'form',	    			 
					    			 border:false,
					    			 labelSeparator:'：',   
					    			 items:[{
					    				 xtype:'textfield',
					    				 layout:'form',
					    				 id:'color_processRunWarn',
					    				 fieldLabel:'[作业流]发生异常不影响流转',
					    				 readonly:true,		    				
					    				 style:'margin-left:30px',
					    				 border:false
					    			 }]
			    			        },{
					        	  	 columnWidth:.51,
					        	  	 layout:'form',	    			 
					    			 border:false,
					    			 labelSeparator:'：',   
					    			 items:[{
					    				 xtype:'textfield',
					    				 layout:'form',
					    				 id:'color_processEndError',
					    				 fieldLabel:'[作业流]异常结束',
					    				 readonly:true,		    				
					    				 border:false
					    			 }]
			    			        },{
					        	  	 columnWidth:.51,
					        	  	 layout:'form',	    			 
					    			 border:false,
					    			 labelSeparator:':',   
					    			 items:[{
					    				 xtype:'textfield',
					    				 layout:'form',
					    				 id:'color_processEnd',
					    				 fieldLabel:'[作业流]正常结束',
					    				 readonly:true,		    				 
					    				 border:false
					    			 }]
			    			        }
			    			        //作业流实例颜色配置结束
								
								
								
								
            	        
            	        ]
	        });
    	 
    	 //频率设置
		 this.dateConfig = new JFUI.form.FieldSet(
	        {
	            title : "时间配置",  labelWidth : 160, checkboxToggle:false, region : "center",autoHeight : true, collapsed : false, collapsible : true,frame:false,
	            layout:'formtable',xtype:'form',layoutConfig : {columns:1,formWidth:'100%'},id:'dateConfig',
	    		items:[
                        {xtype:'numberfield', fieldLabel:'作业监控频度',id:'date_freq_monitorScan',border:false,allowBlank:false,msgTarget :'under',html:'秒'},
                        {xtype:'numberfield', fieldLabel:'文件事件的监控频度',id:'date_freq_fileScan', border:false,allowBlank:false,msgTarget :'under',html:'秒'},
                        {xtype:'numberfield', fieldLabel:'作业流查看跨度',id:'date_duration_view_instance', border:false,allowBlank:false,msgTarget :'under',html:'天'}
	    		      ]
	        });
		 //目录设置
		 this.pathConfig = new JFUI.form.FieldSet(
				 {
					 title : "目录配置",  labelWidth : 180, checkboxToggle:false, region : "center",autoHeight : true, collapsed : false, collapsible : true,frame:false,
					 layout:'formtable',xtype:'form',layoutConfig : {columns:1,formWidth:'100%'},id:'pathConfig',
					 items:[
					        {xtype:'textfield', fieldLabel:'模板存储目录',id:'path_mxml',border:false,width:800,allowBlank:false,msgTarget :'under',html:"(一个作业流定义产生出一个模板文件)"},
					        {xtype:'textfield', fieldLabel:'计划存储目录',id:'path_plan',border:false,width:800,allowBlank:false,msgTarget :'under',html:"(一个模板文件可以产生多个计划文件)"},
					        {xtype:'textfield', fieldLabel:'本地作业完成文件',id:'path_native_acct',border:false,width:800,allowBlank:false,msgTarget :'under',html:"(一个作业完成会在该文件产生一条相应的记录)"},
					        {xtype:'textfield', fieldLabel:'LSF作业完成文件',id:'path_lsf_acct',border:false,width:800,allowBlank:false,msgTarget :'under',html:"(一个作业完成会在该文件产生一条相应的记录)"},
					        {xtype:'textfield', fieldLabel:'FYRSS作业完成文件',id:'path_fyrss_acct',border:false,width:800,allowBlank:false,msgTarget :'under',html:"(一个作业完成会在该文件产生一条相应的记录)"},
					        ]
				 });
    	
    },
    //初始化化表单容器
    initData:function(){   	    	
    	$.ajax({
			url:"./api/rest/pm/config",
			//url:"./api/rest/pmConfig/color",
			type:"get",//默认get
			async:true,//是否异步 false为同步			
			dataType:"text",//返回数据格式
			success:function(data,dataStatus){							
				data=eval("("+data+")");
				debugger;
				for(k in data){	
					var item = JFUI.getCmp(k);
							if(item){
								if(data[k]){
									item.setValue(data[k]);//赋值
									if(k.indexOf('color_')!=-1){
										$("#"+k).css("backgroundColor",data[k]);//赋值
									}
								}
							}
						
				}
				
				
			},//成功后的返回函数
			error:function(XMLHttpRequest,textStatus, errorThrown){
				tip("出错，请联系管理员");							
			}//失败后的返回函数
		});
    },
   //保存设置
    saveConfig:function(){
    	var pathConfig=JFUI.getCmp("pathConfig").form.el.dom;   	
    	var mxmlPath=pathConfig[0].value;
    	var planPath=pathConfig[1].value;
    	var path_native_acct=pathConfig[2].value;
    	var path_lsf_acct=pathConfig[3].value;
    	var path_fyrss_acct=pathConfig[4].value;
    	
    	
    	var dateConfig=JFUI.getCmp("dateConfig").form.el.dom;   	
    	var monitorScan=dateConfig[0].value;
    	var fileScan=dateConfig[1].value;
    	var viewInstance=dateConfig[2].value;
    	
    	var colorConfig=JFUI.getCmp("colorConfig").form.el.dom;
    	var jobInit=colorConfig[0].value;
    	var jobPend=colorConfig[1].value;
    	var jobRun=colorConfig[2].value;
    	var jobRunSuspend=colorConfig[3].value;
    	var jobEnd=colorConfig[4].value;
    	var jobEndError=colorConfig[5].value;
    	
    	var processInit=colorConfig[6].value;
    	var processRun=colorConfig[7].value;
    	var processRunWarn=colorConfig[8].value;
    	var processEndError=colorConfig[9].value;
    	var processEnd=colorConfig[10].value;
    	
    	var mailConfig=JFUI.getCmp("mailConfig").form.el.dom;   	
    	var mail_smtp_host=mailConfig[0].value;
    	var mail_smtp_port=mailConfig[1].value;
    	var mail_smtp_auth=mailConfig[2].value;
    	var mail_username=mailConfig[3].value;
    	var mail_password=mailConfig[4].value;
    	var mail_fromaddress=mailConfig[5].value;
    	 var params= {
    			 
    		"path_mxml":mxmlPath, //模板保存目录
    		"path_plan":planPath, //计划保存目录
    		
    		"path_native_acct":path_native_acct, //本地资源调度作业事件文件保存目录
    		"path_lsf_acct":path_lsf_acct, //LSF资源调度作业事件文件保存目录
    		"path_fyrss_acct":path_fyrss_acct, //风云资源调度作业事件文件保存目录
    			 
    		"date_freq_monitorScan":monitorScan, //作业状态监控频度
    		"date_freq_fileScan":fileScan, //文件事件的监控频度
    		"date_duration_view_instance":viewInstance, //文件事件的监控频度
    		
    		"color_jobInit":jobInit, //作业未运行
    		"color_jobPend":jobPend, //作业排队中
    		"color_jobRun":jobRun, //作业运行中
    		"color_jobRunSuspend":jobRunSuspend, //作业暂停中
    		"color_jobEnd":jobEnd, //作业正常结束
    		"color_jobEndError":jobEndError,// 作业异常结束:
 		
    		"color_processInit":processInit,//正常运行 
    		"color_processRun":processRun,//正常运行 
    		"color_processRunWarn":processRunWarn, //发生异常不影响作业流流转
    		"color_processEndError":processEndError, //作业流异常结束
    		"color_processEnd":processEnd, //作业流正常结束
    		
    		"mail.smtp.host":mail_smtp_host,//邮箱端口服务器地址
    		"mail.smtp.port":mail_smtp_port,//邮箱端口号
    		"mail.smtp.auth":mail_smtp_auth,//是否身份认证
    		"mail.username":mail_username,//发送者邮箱账号
    		"mail.password":mail_password,//发送者邮箱密码
    		"mail.fromaddress":mail_fromaddress//发送者地址
    	 };
    	//var bool=this.validate(params);//验证
    	 //console.log(params)
    	 params=JSON.stringify( params );//转为字符串
    	 JFUI.lib.Ajax.defaultPostHeader+="; charset=utf-8";
    	 JFUI.Ajax.request(
                    {
                        url :"./api/rest/pm/config",
                       // url :"./api/rest/pmSetConfig/setColor",
                        params :{"data": params},
                        method : "post",
                        success : function (g, h)
                        {
                            var f = JFUI.util.JSON.decode(g.responseText);
                            if (f.status) {
                                tip("成功保存配置！");
                            }
                            else {
                                tip("出错，请联系管理员！");
                            }
                        },
                        failure : function ()
                        {
                            tip("出错，请联系管理员！");
                        }
                    });
    	
    	  
    	
    },
    //复位设置
    reset:function(){
    	JFUI.getCmp("date_freq_monitorScan").setValue('1');
		JFUI.getCmp("date_freq_fileScan").setValue('1');
		JFUI.getCmp("date_duration_view_instance").setValue('200');
		//#000黑色 #40e633亮绿色  #d0830a鹅黄 #FF0000红色  #0000ff蓝色  #ffc0cb粉色
		var color={"color_jobInit":'#999999',"color_jobPend":'#40e633',
					"color_jobRun":'#b3ce4b',"color_jobEnd":'#1B6AB9',
					"color_jobEndError":'#FF0000',
					"color_jobRunSuspend":'#f57c27',
					"color_processInit":'#999999',"color_processRun":'#0000FF',
					"color_processRunWarn":'#FFC0CB',"color_processEndError":'#FF0000',
					"color_processEnd":'#000000'
				}
		
		for(k in color){
			JFUI.getCmp(k).setValue(color[k]);//设置值
			$("#"+k).css('backgroundColor',color[k]);//设置背景颜色
		}
		
  },
 
   
});