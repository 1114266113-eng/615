/**
 * 作业流管理对象。
 * 所有作业流操作都在这儿处理
 */
PM = {
		PATHS:function(){
			//js获取项目根路径 
			function getRootPath() {
			            var pathName = window.location.pathname.substring(1);
			            var webName = pathName == '' ? '' : pathName.substring(0, pathName.indexOf('/'));
			            if (webName == "") {
			                return window.location.host;
			            }
			            else {
			                return window.location.host + '/' + webName;
			            }
			        }
			
			this.basePath = (window.ROOTPATH ? window.ROOTPATH: (window.parent.ROOTPATH ? window.parent.ROOTPATH: ".")); //getRootPath();
			if (this.basePath.charAt(this.basePath.length - 1) == '/') {
			    this.prefix = this.basePath + "api/rest/pm";
			} else {
			    //统一管理rest API 路径
			    this.prefix = this.basePath + "/api/rest/pm";
			}
			this.prefix = window.location.protocol + '//' + this.prefix;
			var PATHSJson = {
				RESTROOT:this.prefix,
			    BASEPATH: this.basePath,
			    ROOTPATH: window.location.protocol + '//' + this.basePath,
			    DEFINITION: this.prefix + '/definition',
			    INSTANCE: this.prefix + '/instance',
			    IMAGE: this.prefix + '/image',
			    JOB: this.prefix + '/job',
			    LIBRARY: this.prefix + '/library',
			    MONITOR: this.prefix + '/monitor',
			    LOG: this.prefix + '/log',
			    SYSTEM: this.prefix + '/system'

			}

			return PATHSJson;
				
		}(),
		/**
		 * 提供下载方法。 Ajax 文件下载
		 */
		download:function(url, data, method){
		    // 获得url和data
		    if( url && data ){ 
		        // data 是 string 或者 array/object
		        data = typeof data == 'string' ? data : jQuery.param(data);        // 把参数组装成 form的  input
		        var inputs = '';
		        jQuery.each(data.split('&'), function(){ 
		            var pair = this.split('=');
		            inputs+='<input type="hidden" name="'+ pair[0] +'" value="'+ pair[1] +'" />'; 
		        });        // request发送请求
		        jQuery('<form action="'+ url +'" method="'+ (method||'post') +'">'+inputs+'</form>')
		        .appendTo('body').submit().remove();
		    };
		},
		tip:function(msg,mode){
			
			if($.messageTip){
				if(!mode){
					$.messageTip.info({
						message:msg,
						fadeInTimeOut : 0.5,   //滑入秒数
						contentTimeOut : 2,  //内容停留秒数
						fadeOutTimeOut : 1, ////滑出秒数
					});
				}else{
					$.messageTip.error({
						message:msg,
						fadeInTimeOut : 0.5,   //滑入秒数
						contentTimeOut : 2,  //内容停留秒数
						fadeOutTimeOut : 1, ////滑出秒数
					});
				}
			}else if(top.MSG){
				top.MSG.tip(msg);
			}else{
				alert(msg);
			}
			
		},
		/**
		 * 跨域访问
		 */
		calliframeFN: function(node){  
			
			
			var hash_url = window.location.hash;
			var hash_items = hash_url.split("#");
			if(hash_items.length>1){
				var hash = "defid="+node.attr("defid")+"&instanceid="+node.attr("instanceid")+"&nodekey="+node.attr("nodekey")+"&jobid="+node.attr("jobid")+"&nodename="+node.attr("nodename")+"&nodetype="+node.attr("nodetype");
				var  datas = hash_items[1].split("&"),
					 data = {};

				for(var i = 0;i<datas.length;i++){
				    var t = datas[i].split("=");
				    data[t[0]] = decodeURIComponent(t[1]);
				}
				
			    if(typeof(exec_obj)=='undefined'){  
			        exec_obj = document.createElement('iframe');  
			        exec_obj.name = 'tmp_frame';  
			        exec_obj.src = data.iframesrc+'#'+hash;  
			        exec_obj.style.display = 'none';  
			        document.body.appendChild(exec_obj);  
			    }else{  
			        exec_obj.src = data.iframesrc+"?" + Math.random()+'#'+hash ;  
			    }  
			}
		       
		},
		showWin:function(data){
			    //top.JFUI.Window
		    	new JFUI.Window({id:data.windId,border:false,plain:true,layout: 'fit',parentWin:window,closable:true,maximizable:true,minimizable:true//是否可放大窗口。
					        ,modal:true,draggable:true,resizable:false,shim:false,animCollapse:false,constrainHeader:true,//window:window,
					   	 	data:data,
							width:data.width,
							height:data.height,
					   	    title:data.title?data.title:"流定义窗口",
					   	    items:[{layout:"fit",border:false,
						        html: "<iframe id='"+data.windId+"_iframe' width='100%' height='100%' frameborder='0' scrolling='"+(data.scrolling?'auto':'no')+"' src='"+data.url+"'></iframe>"
					        }
				            ],
				            listeners:{
						    	hide:function(){
						    		data.callback?data.callback.call(this):null;
						    	}
					        }
					   	    
				 }).show();
		 },
		 closeWin:function(winId){
			 JFUI.getCmp(winId).close();
		 },
		/**
		 * 保存流程定义
		 * @returns
		 */
		savePD:function(data){
			$.ajax({
			     type: data.id?'PUT':'POST',
			     url: this.PATHS.DEFINITION,
			     data:data ,
			     success:function(ret){
			    	 HKPM.$dbid = ret.data;
			    	 if(ret.status){
                    	 PM.tip('作业流保存成功!');
                     }else{
                    	 PM.tip(ret.msg?ret.msg:'作业流保存失败!',1);
                     }
			    		
			     },
			     error:function(ret){
			    	 ret = JSON.parse(ret.responseText)
			    	 PM.tip(ret.msg?ret.msg:'文件产生失败!',1);
			     }
			});
		},
		/**
		 *删除流程定义
		 */
		delPD:function(id){
			$.ajax({
			     type: 'DELETE',
			     url: this.PATHS.DEFINITION+"/"+id,
			     data:{} ,
			     success:function(ret){
			    	 GRID.reload("processDefinitionGrid");
			    		
			     },
			     error:function(ret){
			    	 PM.tip('作业流删除失败!',1);
			     }
			});
		},
		/**
		 * 下载作业流定义为JSON格式文件
		 */
		downloadPD:function(id){
			//debugger;
			PM.download(PM.PATHS.DEFINITION+"/"+id+"/download",{},"get");
		},
		statePD:function(id,state){
			$.ajax({
			     type: 'PUT',
			     url: this.PATHS.DEFINITION+"/"+id+"/state/"+state,
			     data:{} ,
			     success:function(ret){
			    	GRID.reload("processDefinitionGrid");
			     },
			     error:function(ret){
			    	 PM.tip('作业流更新失败!',1);
			     }
			});
		},
		/**
		 * 发起作业流
		 */
		startPD:function(id){
			$.ajax({
			     type: 'POST',
			     url: this.PATHS.INSTANCE,
			     data:{processId:id} ,
			     success:function(ret){
			    	 PM.tip('作业流发起成功!');
			    		
			     },
			     error:function(ret){
			    	 PM.tip('作业流发起失败!',1);
			     }
			});
		},
		/**
		 * 产生LSF格式的作业流定义文件
		 */
		createXml:function(id){
			$.ajax({
			     type: 'POST',
			     url: this.PATHS.DEFINITION+"/"+id+"/xml",
			     data:{} ,
			     success:function(ret){
                     if(ret.status){
                    	 PM.tip('文件产生成功!');
                     }else{
                    	 PM.tip(ret.msg?ret.msg:'文件产生失败!',1);
                     }
			    		
			     },
			     error:function(ret){
			    	 ret = JSON.parse(ret.responseText)
			    	 PM.tip(ret.msg?ret.msg:'文件产生失败!',1);
			     }
			});
		},
		/**
		 * 打开流程定义窗口
		 */
		openPDWin:function(){
			var data = {}; 
			var type = URL.getParameter("type");
			if(type){
				data.compLibType = type;
			}
			var code = URL.getParameter("code");
			if(code){
				data.compLibCode = code;
			}
			data.width=document.body.offsetWidth;//document.body.clientWidth;
			data.height=document.body.offsetHeight;//document.body.clientHeight;
			//data.url=this.PATHS.ROOTPATH+"/com/sunsheen/jfids/pm/definitionEditor.html";
			data.url=this.PATHS.DEFINITION+"/editor";
			data.windId="processDefinitionWin";
			data.callback = function(){
				GRID.reload("processDefinitionGrid");
			}
			PM.showWin(data);
			return;
		},
		/**
		 * 编辑流程定义窗口
		 * @returns
		 */
		editorPDWin:function(d,i,e){
			var isMonitor =false;
			var data = d;
			if(d.store){
				 data = d.store.data.items[i].data;
			}else{
				isMonitor = true;
			}
			if(URL&&URL.getParameter){
				var type = URL.getParameter("type");
				if(type){
					data.compLibType = type;
				}
				var code = URL.getParameter("code");
				if(code){
					data.compLibCode = code;
				}
			}
			
			//if(false){
			//	data.width=top.document.documentElement.clientWidth-40;
			//	data.height=top.document.documentElement.clientHeight-40;
			//}else{
				data.width=document.documentElement.clientWidth-40;
				data.height=document.documentElement.clientHeight-40;
			//}
			
			
			//data.url=this.PATHS.ROOTPATH+"/com/sunsheen/jfids/pm/definitionEditor.html";
			data.url=this.PATHS.DEFINITION+"/editor?isMonitor="+isMonitor;
			if(!i){
				data.windId="processDefinitionWin";
			}else{
				data.windId=i;
			}
			data.callback = function(){
				!isMonitor?GRID.reload("processDefinitionGrid"):null;
			}
			PM.showWin(data);
			return;
		},
		/**
		 * 点击流类型进行流过滤
		 */
		refreshPDGrid:function(n,e){
			if(n.id!="ROOT"){//跟节点排除
		      GRID.reload("processDefinitionGrid","./data/GridData.svt?sqlid=ProcessDefinitionDA.daProcess_definition&code="+n.id);
		     }else{
		      GRID.reload("processDefinitionGrid","./data/GridData.svt?sqlid=ProcessDefinitionDA.daProcess_definition");
		     }
		},
		/**
		 * 上传LSF的xml定义文件
		 */
		updateWin:function(){
			var form = new JFUI.form.FormPanel({
				baseCls: 'x-plain',
				labelWidth: 80,
				fileUpload:true,
				defaultType: 'textfield',
				items: [
						{
							xtype: 'textfield',
							fieldLabel: '模板文件上传',
							id:'definitionUploadPath',
							name: 'file',
							inputType: 'file',
							allowBlank: false,
							blankText: '文件不能为空',
							anchor: '90%'  // anchor width by percentage
						}
				
				]
			});
			var win = new JFUI.Window({
				title: '上传流模板文件',
				width: 400,
				height:110,
				minWidth: 300,
				minHeight: 100,
				layout: 'fit',
				plain:true,
				bodyStyle:'padding:5px;',
				buttonAlign:'center',
				items: form,
				buttons: [{
					text: '上传',
					scope:this,
					handler: function() {
					
						if(form.form.isValid()){
							form.getForm().submit({  
								clientValidation: false,
								scope : this,
								url:this.PATHS.DEFINITION+"/upload",
								params:{filename:JFUI.getCmp('definitionUploadPath').getValue()},
								method : "post",
								//waitMsg : "正在提交数据...",
								success: function(form, action){
									var data = {content:action.result.data};
									data.width=document.documentElement.clientWidth;
									data.height=document.documentElement.clientHeight;
									//data.url="com/sunsheen/jfids/pm/definitionEditor.html";
									data.url=this.PATHS.DEFINITION+"/editor";
									data.windId="processDefinitionUpdateWin";
									data.callback = function(){
										GRID.reload("processDefinitionGrid");
									}
									PM.showWin(data);
									//用转换后的json数据打开作业流编辑窗口
									win.close();
								},    
							   failure: function(){    
								   PM.tip("上传失败!",1);  
							   }
							});							
						}						
				   }
				},{
					text: '取消',
					handler:function(){win.close();}
				}]
			});
			win.show();
			
			
			
		},
		/**
		 * 修改作业流类型
		 */
		showChangeTypeWin:function(){
			var d = JFUI.getCmp("processDefinitionGrid");
		    var b = d.getSelectionModel().getSelections();
		    if (b.length == 0) {
		        tip("请选择要更改类型的的记录！");
		        return;
		    }
		    
		    if(b.length>1){
		    	 tip("只能选择一条数据！");
		         return;
		    }
		    
			DIALOG.show({
		   	 	url:"com/sunsheen/jfids/pm/definition/typeCombo.xhtml",
		   	 	window:window,
			 	width:280,
				height:530,
				data:{grid:d},
		   	    title:"类型更改窗口"
		   });
		},
		/**
		 * 修改作业流类型
		 */
		changeProcessDefinitionType:function(){
			 var p = DIALOG.getParameter();
				if(p.grid){
					
					var sgd, selectDefId,typeId,typeName;
					typeId = $$("flowType").getValue();
					typeName = $$("flowType").getRawValue();
					if(!typeId){
						tip("请选择要更改为的类型节点！");
						return;
					}
					sgd = p.grid.getSelectionModel().getSelections();;
					for (var c = 0; c < sgd.length; c++) {
						selectDefId = sgd[c].data.id;
						JFUI.lib.Ajax.defaultPostHeader += '; charset=utf-8';//解决ajax的post提交，中文乱码问题。
						JFUI.Ajax.request(
								{
									url :this.PATHS.DEFINITION+"/changeType", params : {
										"defId" : selectDefId, "typeId" : typeId,"typeName":typeName
									},
									method : "POST",
									success : function (m, n)
									{
										tip("修改成功！");
										p.grid.getStore().reload({
											params : {
												start : 0, limit : 25
											}
										});
										DIALOG.close();
									},
									failure : function (m, n)
									{
										tip("操作出错，请联系管理员！",1);
									}
								});
					}
				}
		},
		
		
		/**
		 * 双击流程定义窗口的列
		 * @param index
		 * @param row
		 * @returns
		 */
		onDblClickPDRow:function(index,row){
			HKPM.clearData();
			HKPM.$dbid = row.id;
			HKPM.$version = row.version;
			HKPM.$state = row.state;
			HKPM.$creator = row.creator;
			HKPM.$code = row.code;
			HKPM.$type = row.type;
			var defJson = JSON.parse(row.content);
			HKPM.$definitionTextArea.val(JSON.stringify(defJson,false,4));
			HKPM.loadData(defJson);
			PM.closePDWin();	
		},
		/**
		 * 作业流编辑器tab标签备选中事件
		 */
		tabOnSelect:function(title,index){
			if(window.HKPM == undefined){return;}
			//文本tab被选中
			if(index === 1){
				HKPM.$definitionTextArea.val(JSON.stringify(HKPM.exportData(),false,4));
			}
			//设计tab被选中
			if(index === 0){
				HKPM.clearData();
				HKPM.loadData(JSON.parse(HKPM.$definitionTextArea.val()));
			}
			//debugger;
		},
		
		//-----------以下为监控所用----------
		TEMP:{},
		onClickInsTreeNode:function(data){
			if(!data.isLeaf()){
				data.toggle();
	    		//return;
	    	}
			
			
			if(data.id=='root' || data.attributes.data.type){
				return;
			}
			//流图自适应宽度
			/*var iframe = document.getElementById("imagePanel_iframe");
			if(iframe){
				var width = iframe.offsetWidth-20;
				var height = iframe.offsetHeight-20;
				iframe.src=PM.PATHS.IMAGE+"/instance/"+data.attributes.data.id+'/svg?width='+width+'&height='+height;
			}*/
			document.getElementById("imagePanel_iframe").src=PM.PATHS.IMAGE+"/instance/"+data.attributes.data.id+'/svg';
			
			// 显示表格数据
			MANAGE.treeClick(data);
		},
		ondblClickInsTreeNode:function(data){
			data.reload();
		},
		/**
		 * 监控界面，双击节点弹出节点运行监控信息。
		 */
		onDblClickInsImageNode:function(defId,instanceId,id,key,name,type){
			//debugger;
			 //$('#processMonitorNodePropertyWin').window('open');
			 //$('#processMonitorNodePropertyForm').form('load', PM.PATHS.JOB+"/instance/"+instanceId+"/name/"+name+"?web_framework=easyui");
			//没有流转过的节点不弹出窗口
			if(!id){
				return;
			}
			
			var data = {
					setValues:function(render){
						$.ajax({
							url:PM.PATHS.JOB+"/instance/"+instanceId+"/key/"+key+"?web_framework=extjs",
							type:"get",//默认get
							async:false,//是否异步 false为同步			
							//dataType:"text",//返回数据格式
							success:function(data,dataStatus){			
								render(data);
							},
							error:function(data,dataStatus){
								//debugger;
								PM.tip("获取作业运行信息失败!",1);
							}
							
						});
						
					}
			}; 
			
			
			DIALOG.show(
					{
						url:(type=="task")?"./com/sunsheen/jfids/pm/monitor/jobDetailForm.xhtml":"./com/sunsheen/jfids/pm/monitor/jobForm.xhtml",
						window:window,
						width:340,
						height:320,
						data:data,
						iconCls:"app_fatcow_008_png",
						title:"节点运行信息",
						maximizable:false,
					}
				);
			
			
		},
		onClickInsImageNode:function(){
			//debugger;
		}
		//---------监控右键菜单-----
		/**
		 * 重新提交
		 */
		,menu_redo:function(data,m){
			var url = "";
			if(!data.jobId && !data.jobKey){
				url = this.PATHS.INSTANCE+"/"+data.instanceId+"/redo";
			}else{
				if(data.nodeAble=="0"){
					PM.tip("禁用的节点不能重新提交",1);
					return;
				}
				if(!data.jobId){
					PM.tip("未执行节点不能重新提交",1);
					return;
				}
				url = data.jobId?(this.PATHS.JOB+"/"+data.jobId+"/redo"):(this.PATHS.JOB+"/"+data.instanceId+"/"+data.jobKey+"/redo");
			}
			$.ajax({
			     type: 'POST',
			     url: url,
			     data:{jobKey:data.jobKey,jobId:data.jobId,instanceId:data.instanceId} ,
			     success:function(ret){
			    	 if(ret&&ret.msg){
			    		 PM.tip(ret.msg);
			    	 }else{
			    		 PM.tip('重新提交成功!');
			    	 }
			     },
			     error:function(ret){
			    	 ret = JSON.parse(ret.responseText)
			    	 if(ret&&ret.msg){
			    		 PM.tip(ret.msg,1);
			    	 }else{
			    		 PM.tip('重新提交失败!',1);
			    	 }
			    	 
			     }
			});
		}
		/**
		 * 单独执行
		 */
		,menu_alone:function(data,m){
			if(data.nodeAble=="0"){
				PM.tip("禁用的节点不能重新提交",1);
				return;
			}
			if(!data.jobId){
				PM.tip("未执行节点不能执行提交操作",1);
				return;
			}
			var url  = data.jobId?(this.PATHS.JOB+"/"+data.jobId+"/alone"):(this.PATHS.JOB+"/"+data.instanceId+"/"+data.jobKey+"/alone");
			$.ajax({
				type: 'POST',
				url: url,
				data:{jobKey:data.jobKey,jobId:data.jobId,instanceId:data.instanceId} ,
				success:function(ret){
					 if(ret&&ret.msg){
			    		 PM.tip(ret.msg);
			    	 }else{
			    		 PM.tip('单独执行提交成功!');
			    	 }
					
				},
				error:function(ret){
					try{
						ret = JSON.parse(ret.responseText)
						PM.tip(ret.msg?ret.msg:'单独执行提交失败!',1);
					}catch(e){
						PM.tip('单独执行提交失败!',1);
					}
				}
			});
		}
		/**
		 * 往下流转
		 */
		,menu_next:function(data,m){
			var url = data.jobId?(this.PATHS.JOB+"/"+data.jobId+"/next"):(this.PATHS.JOB+"/"+data.instanceId+"/"+data.jobKey+"/next");
			$.ajax({
				type: 'POST',
				url: url,
				data:{jobKey:data.jobKey,jobId:data.jobId,instanceId:data.instanceId} ,
				success:function(ret){
					
					 if(ret&&ret.msg){
			    		 PM.tip(ret.msg);
			    	 }else{
			    		 PM.tip('往下跳转成功!');
			    	 }
				},
				error:function(ret){
					try{
						ret = JSON.parse(ret.responseText)
						PM.tip(ret.msg?ret.msg:'往下跳转失败!',1);
					}catch(e){
						PM.tip('往下跳转失败!',1);
					}
					
				}
			});
		}
		/**
		 * 暂停
		 */
		,menu_pause:function(data,m){
			var url ="";
			if(!data.jobId && !data.jobKey){
				url = this.PATHS.INSTANCE+"/"+data.instanceId+"/able/0";
			}else{
				url = data.jobId?(this.PATHS.JOB+"/"+data.jobId+"/able/0"):(this.PATHS.JOB+"/"+data.instanceId+"/"+data.jobKey+"/able/0");
			}
			$.ajax({
				type: 'PUT',
				url:url ,
				data:{} ,
				success:function(ret){
					
					 if(ret&&ret.msg){
			    		 PM.tip(ret.msg);
			    	 }else{
			    		 PM.tip('暂停成功!');
			    	 }
					//$(m).attr("class","suspend");
					window.location.reload(true); 
				},
				error:function(ret){
					PM.tip('暂停失败!',1);
				}
			});
		}
		/**
		 * 激活
		 */
		,menu_active:function(data,m){
			var url ="";
			if(!data.jobId && !data.jobKey){
				url = this.PATHS.INSTANCE+"/"+data.instanceId+"/able/1";
			}else{
				url = data.jobId?(this.PATHS.JOB+"/"+data.jobId+"/able/1"):(this.PATHS.JOB+"/"+data.instanceId+"/"+data.jobKey+"/able/1");
			}
			$.ajax({
				type: 'PUT',
				url:url ,
				data:{} ,
				success:function(ret){
					PM.tip(ret.msg);
					//$(m).attr("class","running");
					window.location.reload(true); 
				},
				error:function(ret){
					PM.tip(ret.msg,1);
				}
			});
		},
		/**
		 * 作业取消功能或者作业流取消功能
		 */
		menu_cancel:function(data,m){
			//debugger;
			var url ="";
			if(!data.jobId && !data.jobKey){
				url = this.PATHS.INSTANCE+"/"+data.instanceId+"/able/2";
			}else{
				if(data.nodeAble=="0"){
					PM.tip("禁用的节点不能进行取消操作",1);
					return;
				}
				if( !(data.jobState=="10" || data.jobState=="1" || data.jobState=="16") ){
					PM.tip("未运行的节点不能进行取消操作",1);
					return;
				}
				url = data.jobId?(this.PATHS.JOB+"/"+data.jobId+"/able/2"):(this.PATHS.JOB+"/"+data.instanceId+"/"+data.jobKey+"/able/2");
			}
			$.ajax({
				type: 'PUT',
				url:url ,
				data:{} ,
				success:function(ret){
					PM.tip(ret.msg);
					$(m).attr("class","cancel");
					
				},
				error:function(ret){
					PM.tip(ret.msg,1);
				}
			});
		},
		/**
		 * 设置作业状态为正常完成
		 */
		menu_stateOk:function(data,m){
			if(!data.jobId&&!data.instanceId){
				PM.tip("操作不成功",1);
				return;
			}
			var url = this.PATHS.JOB+"/"+data.jobId+"/state/2";
			if(!data.jobId&&data.instanceId){
			    url = this.PATHS.INSTANCE+"/"+data.instanceId+"/state/2";
			}
			
			
			$.ajax({
				type: 'PUT',
				url:url ,
				data:{} ,
				success:function(ret){
					PM.tip(ret.msg);
					window.location.reload(true); 
				},
				error:function(ret){
					PM.tip(ret.msg,1);
				}
			});
		},
		/**
		 * 打开流定义
		 */
		menu_openDef:function(data,m){
			var url = this.PATHS.DEFINITION+"/instanceid/"+data.instanceId;
			$.ajax({
				type: 'get',
				url:url ,
				data:{} ,
				success:function(ret){
					PM.editorPDWin(ret.data);
					
				},
				error:function(ret){
					PM.tip(ret.msg,1);
				}
			});
		},
		/**
		 * 登录系统
		 */
		menu_login:function(data,m){
			
		},
		/**
		 * 下载流程图
		 */
		menu_download:function(data,m){
			PM.download(PM.PATHS.IMAGE+"/instance/"+data.instanceId,{},"get");
		}
		
		
		//----------------监控树分页方法---------------------------
		,
		TREE:function(){
			var currPageNo= 1
			var curTab = null;
			var size = 0;
			var rows = 1000;
			
			function getTree(A,B){
				if (typeof (A) == "string") {
		            A = $$(A)
		        }
		        A.operBox = {};
		        A.modifiedNode = {};
		        A.modifiedData = {};
		        if (!A.loader) {
		            alert("无法找到树[" + A.id + "]的数据源")
		        }
		        if (B) {
		            A.loader.dataUrl = B
		        }
		        A.loader.baseParams.page=currPageNo;
		        //A.loader.baseParams.rows=rows;
		        
		        var attrs = A.root.childNodes[0];
		        if(attrs&&attrs['attributes']){
		        	size = parseInt(attrs['attributes'].data.size);
		        }

		        A.root.reload()
		        
			}
			
			
			function dataSize(A){
				//treeMenu();
				if(A.childNodes.length>0){
					var attrs = A.childNodes[0];
					if(attrs&&attrs['attributes']){
						var st = attrs['attributes'].data.size;
						var rs = attrs['attributes'].data.rows;
						if(st){
							size = parseInt(st);
							rows = parseInt(rs);
							if(currPageNo*rows<size){
								$$("nextBtn").setDisabled(false);
								$$("lastBtn").setDisabled(false);
							}else{
								$$("nextBtn").setDisabled(true);
								$$("lastBtn").setDisabled(true);
							}
						}else{
							//$$("nextBtn").setDisabled(true);
							//$$("lastBtn").setDisabled(true);
						}
					}
				}
			}
			 
			function getCurrTabId(){
				 return curTab.id;
		    }
			function getCurrTab(){
				 return curTab;
			}
			 // 初始化信息。当tab标签切换时触发调用
			function init(tab){
				 currPageNo=1;
				 curTab = tab.activeTab;
				 refresh();
				 $$("fristBtn").setDisabled(true);
				 $$("preBtn").setDisabled(true);
			}
			
			function btn_first(btn){
				currPageNo=1;
				getTree(getCurrTabId())
				btn.setDisabled(true);
				$$("preBtn").setDisabled(true);
				if(currPageNo*rows<size){
					$$("nextBtn").setDisabled(false);
					$$("lastBtn").setDisabled(false);
				}else{
					$$("nextBtn").setDisabled(true);
					$$("lastBtn").setDisabled(true);
				}
			}
			function btn_pre(btn){
				currPageNo--;
				getTree(getCurrTabId())
				
				if(currPageNo<1){
					currPageNo=1;
					btn.setDisabled(true);
					$$("fristBtn").setDisabled(true);
					//$$("preBtn").setDisabled(true);
					$$("nextBtn").setDisabled(false);
					$$("lastBtn").setDisabled(false);
				}else{
					if(currPageNo==1){
						$$("fristBtn").setDisabled(true);
						$$("preBtn").setDisabled(true);
					}
					
					if(currPageNo*rows<size){
						$$("nextBtn").setDisabled(false);
						$$("lastBtn").setDisabled(false);
					}
				}
			}
			function btn_next(btn){
				currPageNo++;
				getTree(getCurrTabId())
				if(currPageNo*rows>=size){
					btn.setDisabled(true);
					$$("fristBtn").setDisabled(false);
					$$("preBtn").setDisabled(false);
					//$$("nextBtn").setDisabled(false);
					$$("lastBtn").setDisabled(true);
				}
			}
			function btn_last(btn){
				
				currPageNo=parseInt(Math.ceil(size/rows));
				
				getTree(getCurrTabId())
				btn.setDisabled(true);
				$$("nextBtn").setDisabled(true);
				
				$$("fristBtn").setDisabled(false);
				$$("preBtn").setDisabled(false);
			}
			function refresh(btn){
				currPageNo=1;
				getTree(getCurrTabId());
			}
			
			return {
				INIT:init,
				SIZE:dataSize,
				FIRST:btn_first,
				PRE:btn_pre,
				NEXT:btn_next,
				LAST:btn_last,
				REFRESH:refresh
			}
			
		}()
		,
		/**
		 * 删除作业流实例缓存
		 */
		delInsCache:function(id){
			$.ajax({
				url:PM.PATHS.MONITOR+"/cache/instance/"+id,
				type:"delete",//默认get
				async:false,//是否异步 false为同步			
				success:function(data,dataStatus){			
					PM.tip("删除作业流实例缓存成功!");
					GRID.reload("instanceIdGrid");
				},
				error:function(data,dataStatus){
					PM.tip("获取作业流实例失败!",1);
				}
				
			});
		},
		/**
		 * 删除作业映射缓存
		 */
		delJobCache:function(id){
			$.ajax({
				url:PM.PATHS.MONITOR+"/cache/job/"+id,
				type:"delete",//默认get
				async:false,//是否异步 false为同步			
				success:function(data,dataStatus){			
					PM.tip("删除作业映射缓存成功!");
					GRID.reload("jobIdGrid");
				},
				error:function(data,dataStatus){
					PM.tip("获取作业映射信息失败!",1);
				}
				
			});
		},
		/**
		 * 重做任务，包含作业流参数
		 */
		redo:function(id,data){
			if(!id){
				PM.tip("未执行节点不能重新提交",1);
				return;
			}
			$.ajax({
				url:PM.PATHS.JOB+"/redo/"+id,
				type:"POST",//默认get
				data:data,
				async:false,//是否异步 false为同步			
				success:function(data,dataStatus){			
					PM.tip("作业重新提交成功!");
				},
				error:function(data,dataStatus){
					PM.tip("作业重新提交失败!",1);
				}
				
			});
		},
		
		//------------------以下和构件库有关---------------
		/**
		 * 向构件库中添加构件
		 */
		createComp:function(t){
			
		}
		
		//-----------------以下为流配置有关---------------
		,
		processVariablesSetting:function(data){
			new VariablesConfigWindow(data).show();
		}
		
		
}








