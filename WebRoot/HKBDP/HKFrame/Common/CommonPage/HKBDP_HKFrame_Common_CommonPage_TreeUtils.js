var HKBDP_HKFrame_Common_CommonPage_TreeUtils = {
	//作者：Administrator
	//创建时间：2014-12-23 16:02:06
	//描述：
	filterTreeDataByText:function(treeId,filterInputId){
		var tree = JFUI.getCmp(treeId);
		var filter = new JFUI.tree.TreeFilter(tree, {
			clearBlank : true,
			autoClear : true
		});
		//保存上次隐藏的空节点
		var showPkgs = [];
		var hidePkgs = [];
		var field = JFUI.get(filterInputId);
		tree.root.reload();
		field.on("keyup", function(e) {
		   var text = field.dom.value;
		   //先要显示上次隐藏掉的节点
		   JFUI.each(hidePkgs, function(n) {
		   	   n.ui.show();
		   });
		
		   //如果输入的数据不存在，就执行clear()
		   if (!text) {
		      filter.clear();
		      return;
		   }   
		   tree.expandAll();
		  
		   showPkgs = [];
		   hidePkgs = [];
		   
		   var contains = function(e,a){
		   	 for(var n=0; n<a.length; n++){
		   	 	if(e == a[n]){
		   	 		return true;
		   	 	}
		   	 }
		   	 return false;
		   };
		   
		   var traverse = function(n,a){
		   	 if(!contains(n,a)){
		   	 	a.push(n);
		   	 	if(n.parentNode != null){
					traverse(n.parentNode,a);
		   	 	}
		   	 }
		   };
		   
		   //根据输入制作一个正则表达式，'i'代表不区分大小写
		   var re = new RegExp(JFUI.escapeRe(text), "i");
		   tree.root.cascade(function(n){
			   if(!n.isRoot && re.test(n.text)){
				  traverse(n,showPkgs);
			   }
		   });
		
		   tree.root.cascade(function(n){
			   if(!contains(n, showPkgs)){
				  n.ui.hide();
				  hidePkgs.push(n);
			   }
			});
		}); 

		return;
	}
,
	//作者：Administrator
	//创建时间：2014-12-23 16:02:06
	//描述：
	searchDataOntree:function(treeId,filterInputId){
		var tree = JFUI.getCmp(treeId);
		var filter = new JFUI.tree.TreeFilter(tree, {
			clearBlank : true,
			autoClear : true
		});
		//保存上次隐藏的空节点
		var showPkgs = [];
		var hidePkgs = [];
		var field = JFUI.get(filterInputId);
		tree.root.reload();
		field.on("keyup", function(e) {
		   var text = field.dom.value;
		   //先要显示上次隐藏掉的节点
		   JFUI.each(hidePkgs, function(n) {
		   	   n.ui.show();
		   });
		
		   //如果输入的数据不存在，就执行clear()
		   if (!text) {
		      filter.clear();
		      return;
		   }   
		   tree.expandAll();
		  
		   showPkgs = [];
		   hidePkgs = [];
		   
		   var contains = function(e,a){
		   	 for(var n=0; n<a.length; n++){
		   	 	if(e == a[n]){
		   	 		return true;
		   	 	}
		   	 }
		   	 return false;
		   };
		   
		   var traverse = function(n,a){
		   	 if(!contains(n,a)){
		   	 	a.push(n);
		   	 	if(n.parentNode != null){
					traverse(n.parentNode,a);
		   	 	}
		   	 }
		   };
		   
		   //根据输入制作一个正则表达式，'i'代表不区分大小写
		   var re = new RegExp(JFUI.escapeRe(text), "i");
		   tree.root.cascade(function(n){
			   if(!n.isRoot && re.test(n.text)){
				  traverse(n,showPkgs);
			   }
		   });
		
		   tree.root.cascade(function(n){
			   if(!contains(n, showPkgs)){
				  n.ui.hide();
				  hidePkgs.push(n);
			   }
			});
		}); 

		return;
	}
,
}
