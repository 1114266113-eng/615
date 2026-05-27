var SubprocessesConfigWindow={
	getView: function(obj,inindata,base){
		if(obj && typeof(obj.callback) !=undefined) this.callBack=obj.callback;
		var modechecked=false;
		var skey="";
		var sid="";
		if(inindata){
			if(inindata.mode==1) modechecked=true;
			if(inindata.key){
				var skey=inindata.key;
			}
			if(inindata.id){
				var sid=inindata.id;
			}
		}
		var nkey="",nname="",ndesc="";
		if(base){
			if(base.key) nkey=base.key;
			if(base.name) nname=base.name;
			if(base.desc) ndesc=base.desc;
		}
		var window=new JFUI.Window({
			width: 620,height: 450,title: "子作业流配置窗口", resizable : false, modal:true,
			items:new JFUI.Panel({
				width: 620,height: 450,border:false,
				  items:new JFUI.Panel({
					  width: 620,height: 450,border:false,layout: "form",labelWidth:'1',
					  items:[
					         {
					        	 html:"必填项*(两者都存在的情况下以子流程ID为准)",border:false,margins:'5 0 5 10'
					         },
					         {
					        	 xtype:'checkbox',boxLabel:'异步执行',labelSeparator:'', margins:'0 0 0 -93',id:"asynchronous",checked:modechecked
					         },
					         {
					        	 xtype:"panel",layout:"column",width:"100%",border:false,margins:'5 0 12 0',
					        	 items:[
					        	        {
					        	        	html:"*子流程key:",width:"11%",border:false
					        	        },
					        	        {
					        	        	 xtype:"textfield",id:"key",width:"65%",value:skey
					        	        },
					        	        {
					        	        	xtype:"button",id:"key_button",width:"10%",text:"选择",margins:'0 0 0 25',
					        	        	handler: function(){
					        	        		FlowSelectorWindow.getView(function(key){
					        	        			JFUI.getCmp("key").setValue(key);
					        	        		},'key');
					        	        	}
					        	        }
					        	       ]
					         },
					         {
					        	 xtype:"panel",layout:"column",width:"100%",border:false,margins:'0 0 8 0',
					        	 items:[
					        	        {
					        	        	html:"*子流程ID:",width:"11%",border:false
					        	        },
					        	        {
					        	        	 xtype:"textfield",id:"sid",width:"65%",value:sid
					        	        },
					        	        {
					        	        	xtype:"button",id:"id_button",width:"10%",text:"选择",margins:'0 0 0 25',
					        	        	handler: function(){
					        	        		FlowSelectorWindow.getView(function(id){
					        	        			JFUI.getCmp("sid").setValue(id);
						        	        	},'id');
					        	        	}
					        	        }
					        	       ]
					         },
					         {
					        	 html:"---子流程Key表示按照该Key的最新版本发起流程；子流程ID表示按照流程定义ID发起流程---",border:false,margins:'0 0 15 30'
					         },
					         {
					        	 html:"其他",border:false,margins:'0 0 5 10'
					         },
					         {
					        	 xtype:"panel",layout:"column",width:"100%",border:false,margins:'0 0 12 31',
					        	 items:[
					        	        {
					        	        	html:'key:',width:"4%",border:false
					        	        },
					        	        {
					        	        	 xtype:"textfield",id:"bid",width:"80%",disabled:true,value:nkey,
					        	        },
					        	       ]
					         },
					         {
					        	 xtype:"panel",layout:"column",width:"100%",border:false,margins:'0 0 12 25',
					        	 items:[
					        	        {
					        	        	html:"名称:",width:"5%",border:false
					        	        },
					        	        {
					        	        	 xtype:"textfield",id:"bname",width:"80%",disabled:true,value:nname
					        	        },
					        	       ]
					         },
					         {
					        	 xtype:"panel",layout:"column",width:"100%",border:false,margins:'0 0 0 25',
					        	 items:[
					        	        {
					        	        	html:"描述:",width:"5%",border:false,value:ndesc
					        	        },
					        	        {
					        	        	 xtype:"textarea",id:"description",width:"80%",height:"120",value:ndesc
					        	        },
					        	       ]
					         }
					    ]
				  })
			}),
			buttons:[
			         {
			        	 text:"确定",scope:this,handler:function(){
			        		 var asynchronous=JFUI.getCmp("asynchronous");
			        		 var key=JFUI.getCmp("key").getValue();
			        		 var id=JFUI.getCmp("sid").getValue();			        				     
			        		 var mode=0;
			        		 if(asynchronous.checked){
			        			 mode=1;
			        		 }
			        		 var backdata={
			        				 "mode":mode,
			        				 "id":  id,
			        				 "key": key
			        		 }
			        		  var bkey = JFUI.getCmp("bid").getValue();
				    	      var bname = JFUI.getCmp("bname").getValue();
				    	      var desc = JFUI.getCmp("description").getValue();
			        		 var base={
			        				 "key":bkey,
			        				 "name":bname,
			        				 "desc":desc
			        		 }
			        		 if(this.callBack){
			        			 this.callBack.call(this.scope,backdata,base);
			        		 }
			        		 window.close();
			        	 }
			         },
			         {
			        	 text:"取消",handler:function(){
			        		 window.close();
			        	 }
			         }
			        ]
		})
		window.show();
	}
}