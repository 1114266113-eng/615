PM_EXT={
		ON_READY:function(svg){
			//alert(svg);
		    //$("#processContainer").html("<text id=\"processImageTime\" text-anchor=\"middle\" x=\"5\" y=\"111\" style=\"cursor:text;font-size:1.6em;font-weight:bold;font-style:italic;fill:#90333E;\">这是自定义文字.</text>");
		
		},
		//
		MENU:{
				"property":function(n){
					 var data = $(n);
					PM.onDblClickInsImageNode(data.attr("defid"),data.attr("instanceid"),data.attr("jobid"),data.attr("nodekey"),data.attr("nodename"),data.attr("nodetype"));
				},
				"redoExt":function(n){
				    var data = $(n);
				    console.log(data);
					//alert(data.attr('jobid'));
				    //该变量为瞬时变量，不会持久化。
				    PM.redo(data.attr('jobid'),{AAA:123,CCC:"这是中文参数",BBB:'this is character'});
				}
			   ,
			   DISABLE_ON_INSTANCE_DELETE:["redo","pause","next","active","cancel"]
		}
		,
		CALLBACK_JOB_INVOKE:function(t){
			//debugger;
		},
		EVENT_CLICK_JOB_NODE:function(n){
			//alert(n);
		},
		EVENT_DBLCLICK_JOB_NODE:function(n){
			
			var nodetype = n.attr("nodetype");

			// 任务节点为task时触发
			if(nodetype == "task") {
				(function() {
					var url = "http://" + ROOTPATH + "/com/sunsheen/jfids/pm/workflow/api/HKWF.js"
					var script = document.createElement("script");
			         script.type = "text/javascript";
			         script.src = url;
			         document.body.appendChild(script);
					 
			         // 确保HKWFjs加载
			         var temInterval = setInterval(function(){
			        	 if(HKWF) {
			        		 clearTimeout(temInterval);
			        		 HKWF.showHistoryProcess(n);
				         }
			         },100);
				})()
			}else {
				return true;
			}
			
		},
		// 点击SVG流程图触发
		IMAGE_DBLCLICK_PROCESS : function(n) {
			
			(function() {
				var url = "http://" + ROOTPATH + "/com/sunsheen/jfids/pm/workflow/api/HKWF.js"
				var script = document.createElement("script");
		         script.type = "text/javascript";
		         script.src = url;
		         document.body.appendChild(script);
				 
		         // 确保HKWFjs加载
		         var temInterval = setInterval(function(){
		        	 if(HKWF) {
		        		 clearTimeout(temInterval);
		        		 HKWF.showHistoryProcess(n);
			         }
		         },100);
			})()
		},
		//鼠标右键菜单事件
        EVENT_CONTEXT_MENU:function(e,menu){
			//debugger;
			/*$('#pause', menu).remove();
			$('#alone', menu).remove();
			$('#next', menu).remove();
			$('#redo', menu).remove();
			$('#active', menu).remove();
			$('#cancel', menu).remove();
			$('#zoomin', menu).remove();
			$('#zoomout', menu).remove();
			$('#zoom', menu).remove();
			$('#openDef', menu).remove();
			$('#showJobDetail', menu).remove();
			$('#property', menu).remove();*/
		}
}