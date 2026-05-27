

	 function request(data){
		 $.ajax({
				url : data.url,
				type : data.type || "GET",
				async : data.async || true,
				contentType : data.contentType
						|| "application/x-www-form-urlencoded" + ";charset=utf-8",
				data : data.data || {},
				timeout : data.timeout || 60000,
				success : data.success,
				error : data.error || function(e, messagge) {
					if (messagge == null) {
					} else if (messagge == "timeout") {
						alert(data.url + "请求超时")
					} else if (messagge == "error") {
						alert(e.responseText + "请求错误")
					} else if (messagge == "notmodified") {
						alert(data.url + "notmodified")
					} else if (messagge == "parsererror") {
						alert(data.url + "parsererror")
					}
				}
			});
	 }
	 

	 var treedata={};
	 JFUI.onReady(function(){
	   $$("tree").on("click",
	    function(node){
	        if(node.attributes.data!=undefined){
	          treedata=node.attributes.data;
	          FORM.setFormValues("formdata",node.attributes.data);
	        }else{
	          treedata={id:"",belongto:"",text:"",grade:"0",sequence:"",iconcls:"",memo:""};
	          FORM.setFormValues("formdata",treedata);
	        }
	    });
	 });
	 
	 
	 function insert(){
		 if(treedata&&!treedata.grade){
			tip("未选择节点，无法进新增改操作!"); 
			return;
		 }
		if(JFUI.getCmp("formdata").form.isValid()){
			//如果要保存多个实体，可以用数组
			//保存单个实体，数据全都从页面上的表单中来
	        var json=FORM.getDataMapping({tablename:"",id:"",belongto:"",text:"",grade:"",sequence:"",iconcls:"",memo:""});
	        json.belongto=treedata.id;
	        json.grade=""+(parseInt(json.grade)+1);
	        
	       　var re = /^[1-9]+[0-9]*]*$/; //判断正整数 
			if(json.sequence && !re.test(json.sequence)){
				tip("排序必须为正整数!"); 
				return;
			}else{
				json.sequence=1;
			}
	        
	        
	        
	        var data = {data:json,
	        		type:"POST",
	        		url:"http://"+ROOTPATH+"/api/rest/pm/definition/type/add",
	        		 success:function(ret){
						  $$("tree").root.reload();
						  FORM.reset("formdata");
						  TOPBAR.cancel();
		                  tip("数据新增成功");
					 },
					 error:function(ret){
						 var d =  eval("("+ret.responseText+")")
						 if(d){
						   tip(d.msg); 
						 }else{
						   tip("数据新增失败"); 
						 }
					 }
	        }
	        request(data);
	        
		}else{
			tip("输入项有错，请检查...");
		}
	}

		function update(){
			
			if(treedata&&!treedata.grade){
				tip("未选择节点，无法进行修改操作!"); 
				return;
			}
			if(treedata&&!treedata.id){
				tip("不能修改根节点信息!"); 
				return;
			}
			
			if(JFUI.getCmp("formdata").form.isValid()){
				var json = FORM.getDataMapping({tablename:"",id:"",belongto:"",text:"",grade:"",sequence:"",iconcls:"",memo:""});
				var re = /^[1-9]+[0-9]*]*$/; //判断正整数 
				if(json.sequence && !re.test(json.sequence)){
					tip("排序必须为正整数!"); 
					return;
				}else{
					json.sequence=1;
				}
		        
				
				 var data = {
						 data:json,
						 type:"POST",
						 url:"http://"+ROOTPATH+"/api/rest/pm/definition/type/update",
						 success:function(){
							 $$("tree").root.reload();
							 FORM.reset("formdata");
							 TOPBAR.cancel();
			                 tip("数据修改成功");
						 },
						 error:function(ret){
							 var d =  eval("("+ret.responseText+")")
							 if(d){
							   tip(d.msg); 
							 }else{
								 tip("数据修改失败"); 
							 }
						 }
						 };
			        request(data);
			        
			        
			}else{
				tip("输入项有错，请检查...");
			}
		}
		
		
		
		function del(){
			if(treedata&&!treedata.grade){
				tip("未选择节点，无法进行删除操作!"); 
				return;
			}
			if(JFUI.getDom("id").value!=""){
			  MSG.confirm("是否确认删除？",function(ok){
				if(ok == "yes"){
					 var data = {
							 data:FORM.getDataMapping({tablename:"",id:""}),
							 type:"POST",
							 url:"http://"+ROOTPATH+"/api/rest/pm/definition/type/delete",
							 success:function(){
								 $$("tree").root.reload();
								 TOPBAR.cancel();
								 FORM.reset("formdata");
								 tip("数据删除成功");
							 },
							 error:function(ret){
								 var d =  eval("("+ret.responseText+")")
								 if(d){
								   tip(d.msg); 
								 }else{
									 tip("数据删除失败"); 
								 }
							 }
							 };
				        request(data);
					
					
				}
			  });
			}else{
				//tip("输入项有错，请检查...");
				tip("不能删除根节点信息!"); 
			}
		}
	
		TOPBAR.buttonClick=function(btn){
			$("#id").attr("readOnly",false);
			if(null != btn){
				if(btn.type=="update"){
				  if (treedata && !treedata.grade) {
			            tip("未选择节点，无法进行修改操作!");
			            TOPBAR.refresh();
			            return;
			        }
			        if (treedata && !treedata.id) {
			            tip("不能修改根节点信息!");
			            TOPBAR.refresh();
			            return;
			        }
			        $("#id").attr("readOnly","true");
//					$$("id").setDisabled(true);
				}
				
				if(btn.type=="insert"){
					if (treedata && !treedata.grade) {
			            tip("未选择节点，无法进行新增操作!");
			            TOPBAR.refresh();
			            return;
			        }
				}
			}
			
		}