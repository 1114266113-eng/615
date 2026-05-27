/**
 * 返回值为userIds和userNames
 * @type 
 */
JFUI.ns('ParticipantSelector');
JFUI.lib.Ajax.defaultPostHeader += '; charset=utf-8';//解决aajax的post提交，中文乱码问题。
JFUI.BLANK_IMAGE_URL = './ui/jfui/resources/images/default/s.gif';
var ParticipantSelector = 
{   /**
     obj:json个数数据。包含回调函数(callback),作用域,和初始化数据(init二维数组格式[[],[]])。
	   如:{
                        scope : this,
						init:[['10001','肖辉','13008169902','用户'],['10002','你好','130081696666','角色']],
                        callback : function (userIds,userNames)
                        {
                           alert(ids+"|"+userNames);
                        }
          }
	  isSingle:是单选值还是多选。true/false-默认true
	  btn:是否显示可选择发起人和部门负责人按钮(还可以扩展)
	  mobileFlag:是否在返回值中包含手机号-默认false
	  isRemoveAll:是否可以移除右边的所有数据-默认false
    */
    getView : function (obj, isSingle, btn, mobileFlag,isRemoveAll)
    {
        this.dataType = 0;//0-用户;10-角色；11-组织
        
        if (typeof (obj) == "object") {
            this.scope = obj.scope;
            this.callback = obj.callback;
			this.init = obj.init;
			JFUI.apply(this,obj.params);
			this.removeEvent = obj.removeEvent;//@SS 2014-07-22.移除右边数据项时，触发的函数。
        }
        else {
            this.scope = this;
            this.callback = obj;
        }
        this.isSingle = (isSingle != null) ? isSingle : true;
        this.mobileFlag = (mobileFlag != null) ? mobileFlag : false;
        this.isRemoveAll = (isRemoveAll != null) ? isRemoveAll : false;
		this.winWidth=720;//old 670
		this.winHeight=480;
        var assignerSelectorPanel = this.initPanel(this.isSingle);
        //---
        var btns = [ {
                text : "确认", iconCls : "live_tick_png", scope : this, handler : this.submit
            },
            {
                text : "关闭", iconCls : "ctrl_delete_png", scope : this, handler : this.close
            }];
        //---  
            
      
        if (btn)
        {   
           btns.push(
            {
                text : "发起人", iconCls : "btn-user", scope : this,
                handler : function ()
                {
                    this.callback.call(this.scope, "__start", "[发起人]","0");
                    this.close();
                }
            });
            //以下为自己后来所加2012-05-28
            //2012-07-03暂且注释掉，等需要是再启用。
           /* btns.push(
            {
                text : "部门负责人", iconCls : "btn-super", scope : this,
                handler : function ()
                {
                    this.callback.call(this.scope, "__resp", "[部门负责人]","0");
                    c.close();
                }
            });*/
        }
        this.assignerSelectorWin = new JFUI.Window(
        {
            id : "ParticipantSelectorWin", title : "选择用户或角色["+(this.isSingle?"单选状态]":"多选状态]"), width : this.winWidth, minWidth : 860, 
            height : this.winHeight, minHeight : 480, layout : "fit", border : false, maximizable : true, resizable : true, 
            modal : true, items : [assignerSelectorPanel],
			tbar:btns,
			listeners : {
                'close' : function (o, p, q)
                {   
                   this.destroy();
                }
            }
        });
        
        return this.assignerSelectorWin;
    },
    initPanel : function (isSingle)
    {
    	var deployId = this.deployId;
    	var activityName = this.activityName;
    	 //@SS 2015-07-20 选人窗口改造-参与者类型树
        this.assignerTreePanel = new JFUI.tree.TreePanel(
                {
                    id : "assignerTreePanel",title:"参与者树", region : "west",autoScroll:true,width : 160, split : true, collapsible : true,/*collapseMode:"mini", */
                    
                     loader : new JFUI.tree.TreeLoader({
                        url : "http://"+ROOTPATH+"/api/rest/workflow/participant/type",
                        listeners :{  
                            "beforeload" : function(treeLoader, node){                          
                                this.baseParams= {levelCode:2,index:node.attributes.index,depth:node.getDepth(),type:node.attributes.type,deployId:deployId,activityName:activityName,isLeaf:node.isLeaf()};  
                            }
                        }
                          
                    }), root : new JFUI.tree.AsyncTreeNode({
                        expanded : true
                    }), rootVisible : false, listeners : {
                        "click" : this.clickNode
                        ,scope:this
                    	}
         });
        //@SS 2015-07-20 选人窗口改造-参与者类型树
    	
    	
    	
    	
    	
    	//-----------以下为中间数据列表---------------
        var dataGridStore = new JFUI.data.Store(
        {
            proxy : new JFUI.data.HttpProxy({
                url : "http://"+ROOTPATH+"/api/rest/workflow/participant/detail" //org?deployId="   //+this.deployId
            }), reader : new JFUI.data.JsonReader(
            {
                root : "results", totalProperty : "totalCounts", id : "id", fields : [
               "text","id","type"]
             //  "id", "text", "type", "account","sex","organization","taskSize"]
            }), remoteSort : true
        });
        dataGridStore.setDefaultSort("id", "desc");
        if(!this.notLoad){
	        dataGridStore.load({
	            params : {
	                start : 0, limit : 12,activityName:this.activityName
	            }
	        });
        }
        var checkboxSelectionModel = null;
        if (isSingle) {
            checkboxSelectionModel = new JFUI.grid.CheckboxSelectionModel({
                singleSelect : true
            });
        }
        else {
            checkboxSelectionModel = new JFUI.grid.CheckboxSelectionModel();
        }
        var columnModel = new JFUI.grid.ColumnModel({
            columns : [checkboxSelectionModel, new JFUI.grid.RowNumberer(), //{width:30}//是长度是合适的
               /*{
                header : "ID", dataIndex : "id",
                width : 30
               },*/    
               {
                header : "ID", dataIndex : "id",             
                renderer : function (p, q, o)
                {   
               	
                    var r = o.data.type;
                    var sex = o.data.sex;
                    var account ="";
                    if(r==0){
                     account = (o.data.account?"("+o.data.account+(o.data.organization?"/"+o.data.organization.orgName:"")+")":"")+(o.data.taskSize?"-待办数["+o.data.taskSize+"]":"");
                    }
                    if (sex&&sex == "M") {
                        return '<img src="' + './com/sunsheen/jfids/wps/images/icons/flag/man.png"/>&nbsp;' + p+account;
                    }
                    else if(sex&&sex == "W"){
                        return '<img src="' + './com/sunsheen/jfids/wps/images/icons/flag/women.png"/>&nbsp;' + p+account;
                    }
                    else if(r == "1"){
                        return '<img src="' + './com/sunsheen/jfids/wps/images/icons/flag/users.png"/>&nbsp;' + p+account;
                    }else{
                        return  p+account;
                    }
                },
            /*    width : 70*/
            },{
                header : "名称", dataIndex : "text",
            },{
                header : "类型", dataIndex : "type",renderer: function(value){
                	return  value=="11"? "组织":( value=="00"? "用户":"角色");
                	
                }
            }
            ], defaults : {
                sortable : true, menuDisabled : true, width : 120
            },
            listeners : {
                hiddenchange : function (o, p, q)
                {
                    saveConfig(p, q);
                }
                ,scope:this
            }
        });
        
        this.contactGrid= new JFUI.grid.EditorGridPanel(
        {
            title : "数据列表(选中双击添加)", autoScroll : true, id : "contactGrid", region : "center", height : 380, autoWidth : false, 
            store : dataGridStore, shim : true, trackMouseOver : true, disableSelection : false, loadMask : true,clicksToEdit:1, 
            cm : columnModel, sm : checkboxSelectionModel, viewConfig : {
                forceFit : true, enableRowBody : false, showPreview : false
            },
            bbar : new JFUI.PagingToolbar({
			store:dataGridStore,
            displayInfo:true,
            displayMsg:'{0}-{1}/{2}',
			emptyMsg:'{0}-{1}/{2}',
			query:true,
			pageSize:12,
			nextText:'下一页',
			beforePageText:'页',
			lastText:'最后一页',
			afterPageText:'/ {0}',
			refreshText:'刷新',
			firstText:'第一页',
			prevText:'前一页'
		   })
		 
        });
        this.contactGrid.on("rowclick",function(grid,rowIndex){
        	this.dataType =grid.store.getAt(rowIndex).data.type;
        },this);
        this.contactGrid.on("rowdblclick", function (grid,rowIndex)
        {    
             this.dataType =grid.store.getAt(rowIndex).data.type;
            //@SS 2012-08-29.按钮放在tbar后，在单选情况下，双击数据即表示选中并确定。
             if(this.isSingle){
             this.submit(grid.store.getAt(rowIndex).data,{isTrue:true});
             return;
            }
            //@SS 2012-08-29.
            var x = this.contactGrid;//JFUI.getCmp("contactGrid");
            var p = this.selectedUserGrid;
            var y = p.getStore();
            var B = x.getSelectionModel().getSelections();
            for (var r = 0; r < B.length; r++)
            {
                var s = B[r].data.id;
                var z = B[r].data.text;
                var u = false;
                for (var q = 0; q < y.getCount(); q++) {
                    if (y.getAt(q).data.id == s) {
                        u = true;
                        break;
                    }
                }
                if (!u) {
                    var A = {
                        id : s, name :z,type:this.dataType
                    };
                    var t = new y.recordType(A);
                    p.stopEditing();
                    y.add(t);
                }
            }
        },this);
      //-----------以上为中间数据列表---------------
        
        //--------------------以下为搜索面板---------------------
        this.userSelectorSearchPanel = new JFUI.FormPanel(
        {
            id : "userSelectorSearchPanel", height : 38, region : "north",border:false, layout : "column", bodyStyle : "padding:6px 2px 2px 2px", 
            layoutConfigs : {
                align : "middle"
            },
            keys : {
                key : JFUI.EventObject.ENTER, scope : this, fn : this.search
            },
            defaultType : "label", defaults : {
                margins : "0 0 0 15"
            },
            items : [
            {
                text : "名称: ",width:30
            },
            {
                xtype : "textfield",id:"Q_username_S_LK", name : "Q_username_S_LK", width : 220, maxLength : 256
            },
			 {
                xtype : "panel",  width : 20,border:false
            },
            {
                text : "ID: ",width:30
            },
            {
                xtype : "textfield",id:"Q_userId_S_LK", name : "Q_userId_S_LK", width : 220, maxLength : 256,labelWidth:1
            },
			 {
                xtype : "panel",  width : 20,border:false
            },
            {
                xtype : "button", text : "查询", iconCls : "app_magnifier_png", scope : this, handler : this.search, margins : "0 0 0 40"
            }]
        });
       //--------------------以上为搜索面板---------------------
       
        
        var ccSelectionModel = new JFUI.grid.CheckboxSelectionModel();
        this.selectedUserGrid = new JFUI.grid.EditorGridPanel(
        {
            id : "selectedUserGrid", title : "已选数据(选中双击删除)", layout : "form", region : "center", width : "100%", 
            autoWidth : true, height : this.winHeight-120, autoScroll : true, border : false, 
            store : new JFUI.data.SimpleStore({
                fields : this.init!=null&&this.init.length>0&&this.init[0].length==3?["id", "name","type"]:["id", "name","mobile","type"],data:this.init!=null?this.init:[]//"mobile"
				}),
			trackMouseOver : true, sm : ccSelectionModel, columns : [ccSelectionModel, new JFUI.grid.RowNumberer(), {
                header : "参与者", 
                dataIndex : "name",
                renderer:function(value, cellmeta, record, rowIndex, columnIndex, store){
                	return value+"("+(record.data.type=="00"?"用户":(record.data.type=="10"?"角色":(record.data.type=="11"?"组织":record.data.type)))+")";
                }
            }]
        });
        this.selectedUserGrid.addListener("rowdblclick", function (q, s)
        {
           this.removeAll();
        },this);
		
        var selectedUserGridPanel = new JFUI.Panel(
        {
            layout : "border", region : "east", width : "200", height : "100%", border : false, autoScroll : true, 
            items : [
				new JFUI.Panel(
				{
					region : "west", frame : true, width : 40, margins:"0 1 0 1",
					defaultType : "button", items : [
					{xtype:"panel",height:(this.winHeight-38-30-21*2-24-43)/2}, 
					{
						iconCls : "arrow_arrow_right_png", text : "", scope : this, handler : this.addAll
					},
					{xtype:"panel",height:30},
					{
						iconCls : "arrow_arrow_left_png", text : "", scope : this, handler : this.removeAll
					}]
				}), 
				{
					region : "center", autoScroll : true, items : [this.selectedUserGrid]
				}
			]
        });
        var contactPanel = new JFUI.Panel(
        {
            id : "contactPanel", layout : "border", region : "center", border : false, anchor : "96%,96%", 
            items : [this.userSelectorSearchPanel, this.assignerTreePanel, this.contactGrid]
        });
        if (isSingle != null && isSingle == false) {
            contactPanel.add(selectedUserGridPanel);
            contactPanel.doLayout();
        }
        return contactPanel;
    },
    clickNode : function (node)
    {      
    	   if(!node.isLeaf()){
            node.toggle();
           }
           if (node != null)
           {
               var c = this.contactGrid;
               var a = c.getStore();
               if(node.attributes.data.url){
               	 a.proxy.conn.url = "http://"+ROOTPATH+"/api/rest/workflow/participant/detail"/*+node.attributes.data.url*/;
               }
               a.load({
                   params : {
                       start : 0, limit : 12,
                       beanName : node.attributes.data.beanName,
                       type : node.attributes.data.type
                   }
               });
           }
    },
    clickDepartNodeForRole : function (node)
    {
        if(!node.isLeaf()){
         node.toggle();
        }
        if (node != null)
        {
            var c = this.contactGrid;
            var a = c.getStore();
            a.proxy.conn.url =__fullPath+ "/sysRole/selectRoleByDepart";
            a.baseParams = {
                depId : node.id
            };
           a.reload();
            this.dataType=1;//存储当前点击的数据类型。@SS 2012-08-30
            
        }
    },
    addAll : function ()
    {   
        var g = this.contactGrid;
        var a =this.selectedUserGrid;
        var h = a.getStore();
        var m = g.getSelectionModel().getSelections();
        for (var c = 0; c < m.length; c++)
        {
            var d = m[c].data.id;
            var k = m[c].data.text;
            var type = m[c].data.type;//中间的待选数据
            var f = false;
            for (var b = 0; b < h.getCount(); b++) {
               //打算选择到右边的数据和右边的数据进行对比，如果存在就不添加进去了。比较的条件为相同数据类型下，比较ID（即两个条件）。
                if (h.getAt(b).data.id == d&&(h.getAt(b).data.type==type)) {
                    f = true;
                    break;
                }
            }
            if (!f) {
                var l = {
                    id : d, name : k,type:type
                };
                var e = new h.recordType(l);
                a.stopEditing();
                h.add(e);
            }
        }
    },
    removeAll : function ()
    {
        var c = this.selectedUserGrid;
        var d = c.getSelectionModel().getSelections();
        var a = c.getStore();
        if(!this.isRemoveAll&&(a.data.length==1||a.data.length==d.length)){//必须保证有一条数据
          tip("不能全部删除，必须保留一条数据！");
          return;
        }
        for (var b = 0; b < d.length; b++) {
            c.stopEditing();
            a.remove(d[b]);
            //@SS 2012-08-10
            if(this.removeDate){
             this.removeDate.call(this,d[b].data);
            }
        }
        c.getView().refresh();
    },
    search : function ()
    {   
    	var username = JFUI.getCmp('Q_username_S_LK').getValue();
    	var userId= JFUI.getCmp('Q_userId_S_LK').getValue();
        var b = this.contactGrid;
     
    	var store = b.getStore();
    	store.baseParams = {
           Q_username_S_LK : username,
           Q_userId_S_LK:userId
        };
        store.proxy.conn.url =  "http://"+ROOTPATH+"/api/rest/workflow/participant/serach";
        store.reload();
       
       this.dataType=0;//存储当前点击的数据类型。@SS 2012-06-13
    },
    submit : function (selectedRowdata,isSelectedRowdata)
    {		
		var participants =[];
        if (this.isSingle == null || this.isSingle)
        {  
        	
            if(!isSelectedRowdata.isTrue){//先选中，再通过"确定"按钮来实现//@SS 2012-08-29.
                var c = this.contactGrid;
	            var e = c.getSelectionModel().getSelections();
	     
	            for (var b = 0; b < e.length; b++)
	            {
	            	var edata=e[b].data;
	            	participants.push({participant:edata.id,text:edata.text,type:edata.type});    
	            }
            }else{//双击直接选中//@SS 2012-08-29.

                participants.push({participant:selectedRowdata.id,text:selectedRowdata.text,type:selectedRowdata.type});
            }                                                 
        }
        else
        {
            var a = this.selectedUserGrid.getStore();
            
            for (var b = 0; b < a.getCount(); b++)
            {             
            	var adata=a.getAt(b).data;
            	participants.push({participant:adata.id,text:adata.name,type:adata.type});           	           
            }
        }
        if (this.callback != null) {
            this.callback.call(this.scope, participants);
        }
        this.assignerSelectorWin.close();
    },
    close : function ()
    {
    	this.assignerSelectorWin.close();
    }
};




