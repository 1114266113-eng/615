
var TaskConfigWindow={
		
	init: function(initdatas){		
			 var gridDatas=[];
			 var formdatas,allcheck=true,countcheck=false,percentagecheck=false;
			 var commitcheck=false,refusecheck=false,nocheck=true,opencheck=false;
			 var countable=true,percentageable=true,persioncheck=true,choicecheck=false;
			 var customable=true,customcheck=false;var  appointcheck=false;
			 var messagecheck=false,emailcheck=false,aftercheck=false,freejumpcheck=false;
			 var countdata="",percentagedata="";
			 var participanttoolsable=true;
			 var aftercode="",startcode="";
			 var customvalue="",customtype="";
			 var preinterceptors=[];
			 var finishinterceptors=[];
			 var postinterceptors=[];
			 if(initdatas){
				 if(initdatas.preInterceptors){
					 preinterceptors=initdatas.preInterceptors;
				 }
				 if(initdatas.postInterceptors){
					 postinterceptors=initdatas.postInterceptors;
				 }
				 if(initdatas.finishInterceptors){
					 finishinterceptors=initdatas.finishInterceptors;
				 }
				 for(var n=0;initdatas.params&&n<initdatas.params.length;n++){			 
					 switch(initdatas.params[n].key){
					 	case "HKPM_WF_TASK_PARTICIPANTS" : {
					 		var data = initdatas.params[n].value;	
					 		if(data.length==1&&data[0].participant=="HKPM_WF_TASK_PARTICIPANTS_STARTOR"){
					 			break; 
					 		}					 
					 		var element=[]
							 for(var i=0;i<data.length;i++){
								 element.push(data[i].participant);
								 element.push(data[i].participantName);
								 element.push(data[i].type);
								 gridDatas.push(element);
								 element=[];
							 }
					 		 if(data.length>0){
					 			 persioncheck=false,choicecheck=true;
					 			 participanttoolsable=false;
					 		 }
							 break;
				     }
					 case "HKPM_WF_TASK_PARTICIPANTS_CUSTOM":{
						 var customdata=initdatas.params[n].value[0];
						 customvalue=customdata.key;
						 customtype=customdata.type;
						 customable=false;
						 persioncheck=false,customcheck=true;
						 break;
					 }
					 case "HKPM_WF_TASK_ACTION_URL" :{
						 formdatas=initdatas.params[n].value;
						 break;
					     }
					 case "HKPM_WF_TASK_TYPE_MULTI_RULE_TYPE":{
						 decision=initdatas.params[n].value;
						 if(decision==2){
							 commitcheck=true;
							 nocheck=false;
						 }
						 else if(decision==4){
							 refusecheck=true;
							 nocheck=false;
						 }
				         break;
					     }			 			 
					 case "HKPM_WF_TASK_TYPE_MULTI_RULE":{
						 var finishWay=initdatas.params[n].value;
						 var finishData="";
						 for(var j=0;j<initdatas.params.length;j++){
							 if(initdatas.params[j].key=="HKPM_WF_TASK_TYPE_MULTI_RULE_VALUE")
								 var finishData=initdatas.params[j].value;
						 }
				         if(finishWay==0){
				        	 countcheck=true;
				        	 countable=false;
				        	 countdata=finishData;
				        	 allcheck=false;
				         }
				         if(finishWay==2){		        	 
				        	 if(finishData==100){
				        		 allcheck=true;
				        		 percentageable=true;
				        	 }
				        	 else{
				        		 percentagecheck=true;
				        		 allcheck=false;
				        		 percentageable=false;
				        	 }	        	 
				        	 percentagedata=finishData;		      
				         }
				         break;
					  }
					case "HKPM_WF_TASK_TYPE" :{
						if(initdatas.params[n].value=="4"){
							opencheck=true;
							break;
						} 
					}
					case "HKPM_WF_TASK_BASE_SEND_MSG_ABLE" :{
						if(initdatas.params[n].value=="1"){
							messagecheck=true;
						} 
						break;
					}
					case "HKPM_WF_TASK_BASE_SEND_EMAIL_ABLE" :{
						if(initdatas.params[n].value=="1"){
							emailcheck=true;
						}
						break;
					}
					case "HKPM_WF_TASK_BASE_CHANGE_AFTER_PARTICIPANT_ABLE" :{
						if(initdatas.params[n].value=="1"){
							aftercheck=true;
						} 
						break;
					}
					case "HKPM_WF_TASK_BASE_JUMP_FREE_ABLE" :{
						if(initdatas.params[n].value=="1"){
							freejumpcheck=true;
						} 
						break;
					}
					case "HKPM_WF_TASK_EVENT_START_CODE" :{
						 startcode=initdatas.params[n].value;				
						 break;
					}
					case "HKPM_WF_TASK_EVENT_END_CODE" :{
						 aftercode=initdatas.params[n].value;
						 break;
					}
					case "HKPM_WF_TASK_BASE_APPIONT_ABLE":{
						if(initdatas.params[n].value=="1")
							appointcheck=true;
					}
						
				 }
			 }
		}
		 return {
			 "griddatas": gridDatas,
			 "formdatas": formdatas,
			 "allcheck": allcheck,
			 "countcheck": countcheck,
			 "percentagecheck":percentagecheck,
			 "commitcheck":commitcheck,
			 "refusecheck": refusecheck,
			 "nocheck": nocheck,
			 "opencheck": opencheck,
			 "countdata": countdata,
			 "percentagedata":percentagedata,
			 "percentageable":percentageable,
			 "countable":countable,
			 "persioncheck":persioncheck,
			 "choicecheck":choicecheck,
			 "customvalue":customvalue,
			 "customtype":customtype,
			 "customable":customable,
			 "customcheck":customcheck,
			  "messagecheck":messagecheck,
			  "emailcheck":emailcheck,
			  "aftercheck":aftercheck,
			  "freejumpcheck":freejumpcheck,
			  "aftercode":aftercode,
			  "startcode":startcode,
			  "preinterceptors":preinterceptors,
			  "finishinterceptors":finishinterceptors,
			  "postinterceptors":postinterceptors,
			  "participanttoolsable":participanttoolsable,
			  "appointcheck":appointcheck
		   }
	},	
	/*  obj回调函数
	 *  initdatas窗口初始化参数格式如/hearken/WebRoot/com/sunsheen/jfids/pm/workflow/config/js/task.config.data.js
	 *  base 基本页面的三个参数base.key,base.name,base.desc对应key,名称,描述*/    
	getView : function (obj,initdatas,base){
    	var dataobj=this.init(initdatas);
    	var preinterceptorsdata="";
    	var finishinterceptorsdata="";   
    	var postinterceptorsdata="";
    	if(dataobj.preinterceptors){
    		var	preinterceptors=dataobj.preinterceptors;
    		for(i=0;i<preinterceptors.length;i++){
    			preinterceptorsdata=preinterceptorsdata+preinterceptors[i].key+";\n";
    		}
    	}
    	if(dataobj.postinterceptors){
    		var	postinterceptors=dataobj.postinterceptors;
    		for(i=0;i<postinterceptors.length;i++){
    			postinterceptorsdata=postinterceptorsdata+postinterceptors[i].key+";\n";
    		}
    	}
    	if(dataobj.finishinterceptors){
    		var	finishinterceptors=dataobj.finishinterceptors;
    		for(i=0;i<finishinterceptors.length;i++){
    			finishinterceptorsdata=finishinterceptorsdata+finishinterceptors[i].key+";\n";
    		}
    	}
    	var checkboxModel = new JFUI.grid.CheckboxSelectionModel();
        var GridStore = new JFUI.data.SimpleStore(
                {     key:"gridStore",                  
                	fields:["participant","participantName","type"],
                	data:dataobj.griddatas
                });
        var callback=obj.callback;
 		var cModel = new JFUI.grid.ColumnModel(
		        {
		            columns : [ checkboxModel ,new JFUI.grid.RowNumberer(),
		               {
		                header : "ID", dataIndex : "participant",editor:new JFUI.form.TextField()             
		            },{
		                header : "名称", dataIndex : "participantName",editor:new JFUI.form.TextField()
		            },{
		                header : "类型", dataIndex : "type",editor:new JFUI.form.ComboBox({
			                	editable: false,  
			                    displayField: "type",
			                    emptyText : '请选择',
			                    mode: "local", 
			                    valueField:'value',  
			                    displayField:'text',
			                    value:"00",
			                    triggerAction: "all", 
		                	    store: new JFUI.data.SimpleStore({  
		                        fields: ["value","text"],  
		                        data: [["00","用户"], ["11","组织"], ["10","角色"]]  
		                    })  }),	
		                renderer: function(value){
		                	return  value=="11"? "组织":( value=="00"? "用户":(value=="10"?"角色":""));
		                },	              			            
		                }		            
		            ]
		        });		
        var grid=new JFUI.grid.EditorGridPanel({
        	autoScroll : true, id : "Grid", autoWidth : true, height:261,width : "100%",
            store : GridStore, shim : true, loadMask : true, cm : cModel, sm : checkboxModel,viewConfig: {
                forceFit: true
            },
            tbar: [{ pressed: false,enableToggle: false,text: '选择添加', id: 'addBtn',iconCls: 'ctrl_add_png',disabled : dataobj.participanttoolsable,
            handler: function () { 
            	
            	 var h= grid.getStore();
    			 var count=h.getCount();
    			 var initdata=[];
    			 var element=[];
    			 for(var j=0;j<count;j++){   			 	  
    				 element.push(h.getAt(j).data.participant);
    				 element.push(h.getAt(j).data.participantName);
    				 element.push(h.getAt(j).data.type);
    				 initdata.push(element);
    				 element=[];
    			 }
        		 ParticipantSelector.getView({
        			 
        			 init: initdata,
        			 callback:function(user){        		
        			 for(var i=0;i<user.length;i++){
        			   data={participant:user[i].participant,participantName:user[i].text,type:user[i].type}        			        			       			 
        			   var fig=true;
        			   for(var j=0;j<count;j++){        				  
        				  if((data.participant==h.getAt(j).data.participant&&data.type==h.getAt(j).data.type)||data.participant=="") 
        					  fig=false;  
        			   }
        			   if(fig){
        			   var e = new h.recordType(data);
        			   grid.stopEditing();
        			   h.add(e);
        			   }
        			}
        		 }},false).show();
            	}},{ pressed: false,enableToggle: false,text: '删除行', id: 'delBtn',iconCls: 'ctrl_delete_png',disabled : dataobj.participanttoolsable,
            		  handler: function () { 
	            		 var selectData=grid.getSelectionModel().getSelections();
	            		 var store=grid.getStore();
	            		 if(selectData.length==0){
	            			 alert("请选择一条数据！")  
	            			 return;
	            		 }
	            		 if(selectData.length==grid.getStore().getCount()){
	            			 alert("至少保留一条数据！");
	            			 return;
	            		 }
	            		 for(var i=0;i<selectData.length;i++){
	            			 grid.stopEditing();
	            			 store.remove(selectData[i]);
	            		 }
	            		 grid.getView().refresh();
	            		}
            	},{ pressed: false,enableToggle: false,text: '新增行', id: 'addline',iconCls: 'ctrl_add_png',disabled : dataobj.participanttoolsable,
          		  handler: function () { 
	          		     var p = new JFUI.data.Record({  
	          		    	participantName:"",
	          		    	participant:"",
	          		    	type:"00"
	          	         });
          			  	 grid.stopEditing(); 
	            		 var store=grid.getStore();	            		 
	            		 store.insert(store.getCount() , p);
	            		}
         	}],   
        });	
        JFUI.QuickTips.init();
        JFUI.form.Field.prototype.msgTarget='under';
		var window=new JFUI.Window({
	       width:600,height:450, modal:true,resizable : false,renderTo:JFUI.getBody(), 
	       items:new JFUI.TabPanel({
	          activeTab:0,border:false, deferredRender:true,
	          layoutOnTabChange:true,
	          items:[    
	               new JFUI.form.FormPanel({
                     width:"100%",height:450, id:"baseForm",labelWidth:40,layout:"form",
                     deferredRender:true,frame:false,title:"基本",
                     items:[{
                       xtype:"panel",fieldLabel:"Key",layout:"column",border:false,margins:"0 0 0 0",
                       isFormField:true,
                       items:[{
      	                  columnWidth:.4,xtype:"textfield",allowBlank:false, margins:"4 0 0 0",
                          id:"jobKey",blankText:"不能为空，请填写",name:"UserId", disabled:true,
                          value:base.key,anchor:"90%"
                          },{
                           columnWidth:.5,layout:"form",border:false,margins:"0 0 0 0",
                           labelWidth:40,
                           items:{
              	             xtype:"textfield",fieldLabel:"名称",id:"jobName",allowBlank:false,
              	             disabled:true,value:base.name,blankText:"不能为空，请填写", name:"UserName",
                             anchor:"100%"}
                             }]},
                           {
      	              width:"100%",height:30,layout:"column",border: false,frame:false,
			          items:[
			          	{html:"可选择发送短信",width:180, border: false,margins:"10 0 0 50"},
			          	{html:"可选择发送邮件",width:170, border: false,margins:"10 0 0 0"},
			          	{html:"可选择后续参与者",width:120, border: false,margins:"10 0 0 0"}
			          ]},{
      	               width:"100%",height:30,layout:"absolute",border: false,frame:false,
			           items:[
			             {x:60,y:5,xtype:"radio",id:"message",name:'message',boxLabel:'是',checked:dataobj.messagecheck},
			             {x:95,y:5,xtype:"radio",name:'message',boxLabel:'否',checked: !dataobj.messagecheck},
			          	 {xtype:"radio",id:"email",name:'email',boxLabel:'是',x:240,y:5,checked:dataobj.emailcheck},
			          	 {xtype:"radio",name:'email',boxLabel:'否',x:275,y:5,checked: !dataobj.emailcheck}, 
			          	 {xtype:"radio",id:"followparticipant",name:'followparticipant',boxLabel:'是',x:410,y:5,checked: dataobj.aftercheck},
			          	 {xtype:"radio",name:'followparticipant',boxLabel:'否',x:445,y:5,checked: !dataobj.aftercheck}
                       ]},{
          	              width:"100%",height:30,layout:"column",border: false,frame:false,
    			          items:[
    			          	  	{html:"可选择自由跳转",width:155, border: false,margins:"10 0 0 50"},
    			          	    {html:"是否异步",width:110, border: false,margins:"10 0 0 40"},
    			          	    {html:"是否可指派",width:120, border: false,margins:"10 0 0 60"}
    			          ]},{
    	      	               width:"100%",height:30,layout:"absolute",border: false,frame:false,
    				           items:[
    				             {xtype:"radio",id:"freejump",name:'freejump',boxLabel:'是',x:60,y:5,checked: dataobj.freejumpcheck },
			  			         {xtype:"radio",name:'freejump',boxLabel:'否',x:95,y:5,checked: !dataobj.freejumpcheck},
    				          	 {xtype:"radio",id:"asynchronous",name:'asynchronous',boxLabel:'是',x:240,y:5,checked: base.mode==1?true:false},
    				          	 {xtype:"radio",name:'asynchronous',boxLabel:'否',x:275,y:5,checked: base.mode==1?false:true}, 
    				          	 {xtype:"radio",id:"assign",name:'assign',boxLabel:'是',x:415,y:5,checked: dataobj.appointcheck},
    				          	 {xtype:"radio",name:'assign',boxLabel:'否',x:450,y:5,checked: !dataobj.appointcheck}
    	                      ]},{
      	                xtype:"textarea",width:"90%",height:180,fieldLabel:"描述",labelWidth:300,value:base.desc,id:"jobDesc"
                         }]
	                  }),
	             new JFUI.Panel({
		             width:"100%",height:450,layout:"auto",id:"participantForm",
			         frame:false,title:"参与者",
			         items:[{			                           				                    				                    
			           labelWidth:1,xtype:"radio",boxLabel:"发起人",checked:dataobj.persioncheck,
					   id:"participant", name:"participant",anchor:"90%",
					   listeners:{
						    	"click":function(){
						    		JFUI.getCmp("customPanel").hide();
							    	JFUI.getCmp("addBtn").disable();	
						    	    }
								 }},{
					labelSeparator:"", xtype:"radio",boxLabel:"选择",id:"choice",
					checked:dataobj.choicecheck,name:"participant",anchor:"90%",
					listeners:{ 
							    "click":function(){ 												    
							    	JFUI.getCmp("addBtn").enable();	
							    	JFUI.getCmp("delBtn").enable();	
							    	JFUI.getCmp("addline").enable();	
							    	JFUI.getCmp("customPanel").hide();											    
								    }
							 }
					},grid,{
					labelSeparator:"", xtype:"radio",labelWidth:1,boxLabel:"自定义",
					checked:dataobj.customcheck,id:"custom",name:"participant",
					inputValue:"custom", anchor:"90%",
					listeners:{ 
							    "click":function(){ 												    											    											    
							    	JFUI.getCmp("customPanel").show();											    
							    	JFUI.getCmp("addBtn").disable();	
							     }
					         }										    											    
					},{
					xtype:"panel", border: false,id:"customPanel", name:"customPanel",
					layout:"table",hidden: dataobj.customable,forceFit: true,
					cls:"customTable",isFormField:true,
	                items:[{
	            	  xtype:"combo",id:"customCombo",width:80,editable: false, emptyText : '请选择',
	                  mode: "local", value:dataobj.customtype,valueField:'text',  displayField:'text',
	                  triggerAction: "all", 
                	  store: new JFUI.data.SimpleStore({  
                        fields: ["text"],  
                        data: [["java"], ["json"], ["rest"]]  
                        })
	              		},{
					xtype:"textfield",labelSeparator:"",id:"customText",value:dataobj.customvalue,
				    margins:"0 0 0 10", width :478, name:"customContent",anchor:"100%"}]
					}
			      ]}),
	            new JFUI.Panel({
		          width:"100%", height:450,id:"actionForm",frame:false,title:"表单",
		          items:[{
					xtype:"textarea",fieldLabel:"",id:"formValue",labelWidth:1,
				    emptyText:"请输入HKPM_WF_TASK_ACTION_URL......",name:"OneWord",
					allowBlank:false,height:400,width:"99%",value: dataobj.formdatas,
					anchor:"95%"
						}]
	              }),
	           new JFUI.FormPanel({
		          width:440,height:450,id:"decisionForm",layout:"absolute",frame:false,         
		          title:"决策类型", items:[{
				    xtype:"checkbox", boxLabel:"启用会签设置",name:"open",id:"open",x:"10",
					 y:"5", checked:dataobj.opencheck,inputValue:true,
					listeners:{
					    	 "check":function(){
						    		 if(JFUI.getCmp("open").getValue()==true){
						    		 JFUI.getCmp("all").enable();
						    		 JFUI.getCmp("percentage").enable();
						    		 JFUI.getCmp("count").enable();
						    		 JFUI.getCmp("commit").enable();
						    		 JFUI.getCmp("refuse").enable();
						    		 JFUI.getCmp("noResponse").enable();
					    		 }else{
					        		 JFUI.getCmp("all").disable();
						    		 JFUI.getCmp("percentage").disable();
						    		 JFUI.getCmp("count").disable();
						    		 JFUI.getCmp("commit").disable();
						    		 JFUI.getCmp("refuse").disable();
						    		 JFUI.getCmp("noResponse").disable();
								    }
							}
					}								     
				},{
				  border:false,html:"完成规则设定", x:"10",y:"25"
				},{
				  disabled : true,xtype:"radio",boxLabel:"全部完成",name:"way",checked:dataobj.allcheck,
			      id:"all",x:"10",y:"45",value:"all",
			      listeners:{
			    	 "click":function(){									    		 									    	
					    	JFUI.getCmp("number").disable();
					    	JFUI.getCmp("finishedPercentage").disable();											    	
			    	 }}
			    },{
				  xtype:"radio",disabled : true,boxLabel:"完成个数",name:"way", checked:dataobj.countcheck,
			      id:"count",x:"10",y:"65",value:"count",
				  listeners:{
			    	 "click":function(){									    		 									    	
					    	JFUI.getCmp("number").enable();
					    	JFUI.getCmp("finishedPercentage").disable();											    	
			    	 }}
				},{
				 labelWidth:40, disabled : dataobj.countable,labelAlign:"right", xtype:"numberfield",
				 name:"number",id:"number",value:dataobj.countdata,allowDecimals: false, 								
				 emptyText :"请输入大于0的整数", x:"60", y:"85"
				},{
				 labelSeparator:"",xtype:"radio",disabled : true,boxLabel:"完成百分比",name:"way",
				 id:"percentage",x:"10",y:"105",checked:dataobj.percentagecheck,value:"percentage",
				     listeners:{
				    	 "click":function(){									    		 									    	
						    	JFUI.getCmp("number").disable();
						    	JFUI.getCmp("finishedPercentage").enable();											    	
				    	 }}
				},{
				 labelWidth:40,disabled : dataobj.percentageable,labelAlign:"right",xtype:"numberfield",
				 name:"percentage",value:dataobj.percentagedata,emptyText :"0-100的整数",
				 id:"finishedPercentage",x:"60",y:"125"
				},{
				 border:false,html:"决策方式",x:"10",y:"155"
				},{
				 xtype:"radio",id:"commit",name:"decision",x:"10",y:"175",checked: dataobj.commitcheck,
				 value:"commit",disabled : true,boxLabel:"通过" 
			   },{
				 xtype:"radio",id:"refuse",name:"decision",x:"70",y:"175",checked: dataobj.refusecheck,
				value:"refuse",disabled : true,boxLabel:"拒绝"  
			  },{
				 xtype:"radio",id:"noResponse",name:"decision",x:"130",disabled : true,y:"175",
				 checked: dataobj.nocheck,value:"noResponse",boxLabel:"无"
				}]
	         }),
/*	       new JFUI.FormPanel({
			    width:"100%",height:450,id:"enevtForm",layout:"auto", 
			  	frame:false,title:"事件",
			  	items:[{
			  	html:"开始事件(BeanShell代码):",border:false,width:240,margins:"10 0 10 0"
			  		},{
			  		  xtype:"textarea",width:"99%",height:160,id:"startcode",value: dataobj.startcode
			  		},{
			  		  html:"结束事件(BeanShell代码):",border:false,width:240,margins:"10 0 10 0"
			  		},{
			  		  xtype:"textarea",width:"99%",id:"endcode",height:160,value: dataobj.aftercode
			  		 }]
			  }),*/
		   new JFUI.FormPanel({
			    width:"100%",height:450,id:"interceptorForm",layout:"auto",title:"拦截器",
				items:[{
					html:"前置拦截器",border:false,width:"100"
				   },{
					  xtype:"panel",layout:"column",width:"100%",border:false,items:[{
						  columnWidth:.78,xtype:"textarea",id:"beforeInterceptor",disabled:true,height:"100",
						  value:preinterceptorsdata
					  },{
						  xtype:"button",text:"选择",columnWidth:.2,handler:function(){
							  InterceptorWindow.getView(function(result){							 
								 var cmp= JFUI.getCmp("beforeInterceptor"); 
								 cmp.setValue("");
								 dataobj.preinterceptors=result;						 
								 for(var i=0;i<result.length;i++){
									 var value=cmp.getValue()+result[i].key+";\n";
									 cmp.setValue(value);
								 }
							  },dataobj.preinterceptors,"before");
						  }
					  }]					  
				},{
					html:"后置拦截器",border:false,width:"100"
				   },{
					  xtype:"panel",layout:"column",width:"100%",border:false,items:[{
						  columnWidth:.78,xtype:"textarea",id:"afterInterceptor",disabled:true,height:"100",
						  value: postinterceptorsdata
					  },{
						  xtype:"button",text:"选择",columnWidth:.2,handler:function(){
							  InterceptorWindow.getView(function(result){							 
									 var cmp= JFUI.getCmp("afterInterceptor"); 
									 cmp.setValue("");
									 dataobj.postinterceptors=result;	
									 for(var i=0;i<result.length;i++){
										 var value=cmp.getValue()+result[i].key+";\n";
										 cmp.setValue(value);
									 }
								  },dataobj.postinterceptors,"after");
						  }
					  }]					  
				},{
					html:"完成拦截器",border:false,width:"100"
				   },{
					  xtype:"panel",layout:"column",width:"100%",border:false,items:[{
						  columnWidth:.78,xtype:"textarea",id:"finishInterceptor",disabled:true,height:"100",
						  value: finishinterceptorsdata
					  },{
						  xtype:"button",text:"选择",columnWidth:.2,handler:function(){
							  InterceptorWindow.getView(function(result){							 
									 var cmp= JFUI.getCmp("finishInterceptor"); 
									 cmp.setValue("");   
									 dataobj.finishinterceptors=result;	
									 for(var i=0;i<result.length;i++){
										 var value=cmp.getValue()+result[i].key+";\n";
										 cmp.setValue(value);
									 }
								  },dataobj.finishinterceptors,"finish");
						  }
					  }]					  
				}]
			  })]	                           
	     }),
	      buttons:[{
		   		text:"确定",
		   		handler:function(){		        	   			 
		   			 if(!JFUI.getCmp("formValue").getValue()){
		   				 alert("请输入表单项！");
		   				 JFUI.getCmp("formValue").focus();
		   				 return;
		   			 }
		   			 if(JFUI.getCmp("finishedPercentage").getValue()>100 && JFUI.getCmp("percentage").checked){
		   				alert("百分比输入项非法！！");
		   				FUI.getCmp("finishedPercentage").focus();
		   				return;
		   			 }
		   			 var element=[{type:0,participant:"HKPM_WF_TASK_PARTICIPANTS_STARTOR",participantName:"HKPM_WF_TASK_PARTICIPANTS_STARTOR"}];
		   			 if(JFUI.getCmp("choice").checked){
		   			 var element=[]; 
	    	   	  	 var h= grid.getStore();
	    			 var count=h.getCount();			        			 
	                 var jsonToStr=function(a){
	                     if ("string" == typeof a) return a;
	                     var c = [],
	                     b;
	                     for (b in a) c.push("\"" + b + "\":" + ("object" == typeof a[b] && null != a[b] ? jsonToStr(a[b]) : /^(string)$/.test(typeof a[b]) ? "\"" + a[b] + "\"": a[b]));
	                     return "{" + c.join(",") + "}"
	                 };
	    			 for(var j=0;j<count;j++){ 
	    		//		 var str=jsonToStr(h.getAt(j).data);
	    				 element.push(h.getAt(j).data);
	    			 };			        			
		   			 }
	                 var panticipant={
	                		 "key": "HKPM_WF_TASK_PARTICIPANTS",//任务参与者信息
	        	             "name": "参与者",
	        	             "value": element
	                 };
	                 var custemkey="",custemtype="";
	                 if(JFUI.getCmp("custom").checked){
	                	  custemtype=JFUI.getCmp("customCombo").value;
	                	 if(JFUI.getCmp("customText").getValue()){
	                	  custemkey=""+JFUI.getCmp("customText").getValue();
	                	 } else{
	                		 alert("自定义内容栏未填写完整!");
	                		 return;
	                	 }
	                   panticipant={
	        	        	 "key": "HKPM_WF_TASK_PARTICIPANTS_CUSTOM",//任务参与者自定义信息
	        	        	 "name": "任务参与者自定义",
	        	        	 "value": [{key:custemkey,name:"参与者分配器",type:custemtype}]
	        	          }
	                 }
	                 var typeValue="0",taskFig=false;
	                 if(JFUI.getCmp("open").checked){
	                	 typeValue="4";
	                	 taskFig=true;
	                 }
	    	         var taskType={
	    	             "key": "HKPM_WF_TASK_TYPE",//任务类型
	    	             "name": "类型",
	    	             "value": typeValue//默认值：0-一般；2-分支；4-多人
	    	         };
	    	         var type;
	    	         var value;
	    	         if(JFUI.getCmp("count").checked){
	    	        	 type="0";
	    	        	 value=JFUI.getCmp("number").value;
	    	         }else if(JFUI.getCmp("percentage").checked){  
	    	        	 type="2"; 
	    	        	 value=JFUI.getCmp("finishedPercentage").value;
	    	         }else{
	    	        	 type="",value="";
	    	         }
	    	         if(JFUI.getCmp("all").checked){
	    	        	 value="100",type="2";
	    	         }
	    	         if(!taskFig){
	    	        	 value="",type="";
	    	         }
	    	         var multiTask={
	    	             "key": "HKPM_WF_TASK_TYPE_MULTI_RULE",//多人任务规则类型
	    	             "name": "规则",
	    	             "value": type//0-计数；2-百分比
	    	         };
	    	        var multiTaskValue={
	    	             "key": "HKPM_WF_TASK_TYPE_MULTI_RULE_VALUE",//多人任务规则值
	    	             "name": "规则值",
	    	             "value": value//如果“多人任务规则类型”为计数，则该值为大于0的正整数；如果“多人任务规则类型”为百分比，则该值为0-100%之间的数字
	    	         };
	    	        var decision="";
	    	        if(JFUI.getCmp("commit").checked)
	    	        	decision="2";
	   	        	if(value=JFUI.getCmp("refuse").checked)
	   	        		decision="4";
	   	        	if(value=JFUI.getCmp("noResponse").checked)
	   	        		decision="0";
	   	        	if(!taskFig){
	   	        		decision="";
	   	        	}
	                var decisionWay={
	
	       	        	 "key": "HKPM_WF_TASK_TYPE_MULTI_RULE_TYPE",//多人任务决策类型
	       	        	 "name": "决策类型",
	       	        	 "value": decision//0-一般；2-通过；4-拒绝
	                };
	        	    var finishInterceptors= [
	    	              	    /*     {
	    	              	             "key": "com.sunsheen.jfids.pm.interceptor.TaskFinishExecutionInterceptor",
	    	              	             "name": "任务完后后的拦截器",
	    	              	             "type": "java"
	    	              	         }*/
	    	              	     ];
	   	            var action_url={
		             "key": "HKPM_WF_TASK_ACTION_URL",//绑定的表单
		             "name": "表单",
		             "value": JFUI.getCmp("formValue").getValue()//表单值
		            } 
	   	            var messagevalue="0",emailvalue="0",aftervalue="0",participantvalue="0",freejumpvalue="0",appointable="0";
	   	            if(JFUI.getCmp("message").checked)
	   	            	messagevalue="1";
	   	            var message={
	   	            		"key":"HKPM_WF_TASK_BASE_SEND_MSG_ABLE",
	   	           	        "name":"是否发送短信" ,
	   	           	        "value":messagevalue
	   	            }
	       	        if(JFUI.getCmp("email").checked)
	       	        	emailvalue="1";
	   	            var email={
		            		"key":"HKPM_WF_TASK_BASE_SEND_EMAIL_ABLE",
		           	        "name":"是否发送邮件" ,
		           	        "value":emailvalue
		            } //followparticipant participant freejump
	   	         if(JFUI.getCmp("followparticipant").checked)
	   	        	 	aftervalue="1";
	   	          var followParticipant= {   
	   	            	  "key":"HKPM_WF_TASK_BASE_CHANGE_AFTER_PARTICIPANT_ABLE",
	   	          	  	  "name":"是否可选择后续节点参与者" ,
	   	        	      "value":aftervalue   // 1-是、0-否
	   	            	}
	   	       if(JFUI.getCmp("freejump").checked)
	   	    	   freejumpvalue="1";
	   	         var freejump= {    
	   	          	   "key":"HKPM_WF_TASK_BASE_JUMP_FREE_ABLE",
	    	  	       "name":"是否可自由跳转" ,
	    	           "value":freejumpvalue  // 1-是、0-否
	     	     }
	   	         if(JFUI.getCmp("assign").checked)
	   	        	  appointable='1';
	   	         var taskappiont={
	   	        	  "key":"HKPM_WF_TASK_BASE_APPIONT_ABLE",
	    	  	       "name":"是否可指派" ,
	    	           "value":appointable  // 1-是、0-否 
	   	         }
/*	   	         var stratcode={    
	   		  	      "key":"HKPM_WF_TASK_EVENT_START_CODE",
	   		 	  	  "name":"开始事件代码" ,
	   		 	      "value":JFUI.getCmp("startcode").getValue()   
	   	  	     }
	   	         var endcode= {    
	   		  		  "key":"HKPM_WF_TASK_EVENT_END_CODE",
	   		 	  	  "name":"结束事件代码" ,
	   		 	      "value":JFUI.getCmp("endcode").getValue()  
	   	  	     } */	
	    	        var params=[];
	    	        params.push(panticipant);
	    	        params.push(taskType);
	    	        params.push(multiTask);  
	    	        params.push(multiTaskValue);
	    	        params.push(decisionWay);
	    	        params.push(action_url);
	    	        params.push(message);
	    	        params.push(email);
	    	        params.push(followParticipant);
	    	        params.push(freejump);
/*	    	        params.push(stratcode);
	    	        params.push(endcode);*/
	    	        params.push(taskappiont);
	    	        var taskConfig={
	    	        		"finishInterceptors":finishInterceptors,
	    	        		"params":params,
	    	        		"preInterceptors":dataobj.preinterceptors,
	    	        		"finishInterceptors":dataobj.finishinterceptors,
	    	        		"postInterceptors":dataobj.postinterceptors
	    	        }
	    	        
	    	        var jobkey = JFUI.getCmp("jobKey").getValue();
	    	        var jobname = JFUI.getCmp("jobName").getValue();
	    	        var jobdesc = JFUI.getCmp("jobDesc").getValue();
	    	        var  jobmode =   JFUI.getCmp("asynchronous").checked? '1':'0';                                      
	    	        var baseInfo = {
	    	        		key: jobkey,
	    	        		name: jobname,
	    	        		desc: jobdesc,
	    	        		mode: jobmode
	    	        }
	    	        
	    	        if (callback != null) {
	    	            callback.call(this.scope, taskConfig,baseInfo);
	    	        }
		   			window.close();
		   		}},{
	    	    text:"取消",
	    	    handler:function(){
	    	    	window.close();
	    	    }}],           
	    	    plain:true,//true则主体背景透明，false则主体有小差别的背景色，默认为false
	    	    title:"任务节点配置窗口"
	 });
	  	  function setRadioValue(A, C, B) {
		        if (typeof (A) == "string") {
		            A =  JFUI.getCmp(A)
		        }
		        A.items.each(function(D) {
		            if (D.isFormField && D.name == C && B == D.value) {
		                D.setValue(true);
		                D.checked=true;
		            }
		        })
		    };	
        window.show();
		}	
}