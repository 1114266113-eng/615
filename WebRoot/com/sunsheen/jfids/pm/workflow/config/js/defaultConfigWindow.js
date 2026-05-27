var DefaultConfigWindow={
		getView:function(callback,initdata){
			var dataobj=initdata;
	    	var preinterceptorsdata="";
	    	var finishinterceptorsdata="";   
	    	var postinterceptorsdata="";
	    	var This=this;
	    	if(!dataobj){
	    		dataobj={};
	    	}
	    	console.log(dataobj);
	    	if(dataobj && dataobj.preInterceptors){
	    		var	preinterceptors=dataobj.preInterceptors;
	    		for(i=0;i<preinterceptors.length;i++){
	    			preinterceptorsdata=preinterceptorsdata+preinterceptors[i].key+";\n";
	    		}
	    	}
	    	if(dataobj && dataobj.postInterceptors){
	    		var	postinterceptors=dataobj.postInterceptors;
	    		for(i=0;i<postinterceptors.length;i++){
	    			postinterceptorsdata=postinterceptorsdata+postinterceptors[i].key+";\n";
	    		}
	    	}
	    	if(dataobj && dataobj.finishInterceptors){
	    		var	finishinterceptors=dataobj.finishInterceptors;
	    		for(i=0;i<finishinterceptors.length;i++){
	    			finishinterceptorsdata=finishinterceptorsdata+finishinterceptors[i].key+";\n";
	    		}
	    	}
			var griddata=[];
			if(initdata && initdata.params ){
				var param=initdata.params
				for(var i=0;i<param.length;i++){
					var elements=[];
					elements.push(param[i].key);
					elements.push(param[i].value);
					elements.push(param[i].name);
					griddata.push(elements);
				}
			}else{
				griddata=[];
			}
			if(typeof(callback)=='function') 
				this.callback=callback;
	    	var checkboxModel = new JFUI.grid.CheckboxSelectionModel();
			var cModel = new JFUI.grid.ColumnModel(
			        {
			            columns : [ checkboxModel ,new JFUI.grid.RowNumberer(),
			            {
			                header : "KEY", dataIndex : "key",editor:new JFUI.form.TextField()             
			            },{
			                header : "VALUE", dataIndex : "value",editor:new JFUI.form.TextField()
			            },{
			                header : "名称", dataIndex : "name",editor:new JFUI.form.TextField()
			            }		            
			            ]
			        });	
	        var GridStore = new JFUI.data.SimpleStore(
	                {   
	                	key:"gridStore",                  
	                	fields:["key","value","name"],
	                	data:griddata
	                });
	        this.window=window;
			var window= new JFUI.Window({
			width: 600,height: 450,title: "默认配置窗口", resizable : false, modal:true,
			items: new JFUI.TabPanel({
				  activeTab:0,border:false, deferredRender:true,
		          layoutOnTabChange:true,
		          items:[
					new JFUI.Panel({
						width: 600,height: 450,border:false,layout: "auto",title:'参数',
						  items:new JFUI.grid.EditorGridPanel({
					        	autoScroll : true, id : "Grid", autoWidth : true, height:360,
					            store : GridStore, shim : true, loadMask : true, cm : cModel, sm : checkboxModel,viewConfig: {
					                forceFit: true
					            },
					            tbar: [{ pressed: false,enableToggle: false,text: '新增行', id: 'addline',iconCls: 'ctrl_add_png',
					          		  handler: function () { 
					          			     var grid=JFUI.getCmp('Grid');
						          		     var p = new JFUI.data.Record({  
						          		    	key:"",
						          		    	value:"",
						          		    	name:""
						          	         });
					          			  	 grid.stopEditing(); 
						            		 var store=grid.getStore();	            		 
						            		 store.insert(store.getCount() , p);
						            		}
					         	},{ pressed: false,enableToggle: false,text: '删除行', id: 'delBtn',iconCls: 'ctrl_delete_png',
					        		  handler: function () { 
					            			 var grid=JFUI.getCmp('Grid');
						            		 var selectData=grid.getSelectionModel().getSelections();
						            		 var store=grid.getStore();
						            		 if(selectData.length==0){
						            			 alert("请选勾选数据！")  
						            			 return;
						            		 }				            	
						            		 for(var i=0;i<selectData.length;i++){
						            			 grid.stopEditing();
						            			 store.remove(selectData[i]);
						            		 }
						            		 grid.getView().refresh();
						            		}
					            	}] 
					        })
					}),
					new JFUI.FormPanel({
					    width:"100%",height:450,id:"interceptorForm",layout:"auto",title:"拦截器",
						items:[{
							html:"前置拦截器",border:false,width:"100"
						   },{
							  xtype:"panel",layout:"column",width:"100%",border:false,items:[{
								  columnWidth:.78,xtype:"textarea",id:"beforeInterceptor",disabled:true,height:"100",
								  value:preinterceptorsdata
							  },{
								  xtype:"button",text:"选择",columnWidth:.2,scope : this.scope,handler:function(){
									  InterceptorWindow.getView(function(result){							 
										 var cmp= JFUI.getCmp("beforeInterceptor"); 
										 cmp.setValue("");
										 dataobj.preinterceptors=result;
										 This.preinterceptors=result;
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
								  xtype:"button",text:"选择",columnWidth:.2,scope : this.scope,handler:function(){
									  InterceptorWindow.getView(function(result){							 
											 var cmp= JFUI.getCmp("afterInterceptor"); 
											 cmp.setValue("");
											 dataobj.postinterceptors=result;	
											 This.postinterceptors=result;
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
								  value:finishinterceptorsdata
							  },{
								  xtype:"button",text:"选择",columnWidth:.2,scope :this.scope,handler:function(){
									  InterceptorWindow.getView(function(result){							 
											 var cmp= JFUI.getCmp("finishInterceptor"); 
											 cmp.setValue("");   
											 dataobj.finishinterceptors=result;
											 This.finishinterceptors=result;
											 for(var i=0;i<result.length;i++){
												 var value=cmp.getValue()+result[i].key+";\n";
												 cmp.setValue(value);
											 }
										  },dataobj.finishinterceptors,"finish");
								  }
							  }]					  
						}]
					  })
		          ]
			}),
			 buttons:[
			          {
			        	  text:"确定",scope : this,handler:function(){
			        		  this.submit();
			        		  window.close();
			        	  }
			          },
			          {
		        		  text:"取消",scope : this,handler:function(){
		        			  window.close();
			        		 }
			          }
			        ]
		 });
			window.show();
		},
	   submit:function(){
		   var grid=JFUI.getCmp('Grid');
		   var store=grid.getStore();
		   var count=store.getCount();
		   var gridresult=[];
		   for(var i=0;i<count;i++){
			   var element=store.getAt(i).data;
			   var elements={};
			   elements.key=element.key;
			   elements.value=element.value;
			   elements.name=element.name;
			   gridresult.push(elements);
		   }
		   var windowdata={
				   "params":gridresult,
				   "preInterceptors":this.preinterceptors,
				   "postInterceptors": this.postinterceptors,
				   "finishInterceptors": this.finishinterceptors
				   
		   }
		   if(this.callback)  this.callback.call(this.scope,windowdata);
	   }

}