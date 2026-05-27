var JGBUtils = {
		version : "1.0",
		
		//  显示一个windo窗口
		show : function(C) {
			var A = top.StringUtil.autoid20();
			if (C.url.indexOf("?") > 0) {
	            C.url += "&_extdialog=true&_r=" + Math.random()
	        } else {
	            C.url += "?_extdialog=true&_r=" + Math.random()
	        }
			
			var parentWin = C.window || top;
			var dialog = new parentWin.JFUI.Window({
	            id: A,
	            parentWin: parentWin,	// 此属性暂时没有作用
	            data: C.data,
	            layout: "border",
	            width: C.width,
	            height: C.height,
	            minHeight: 100,
	            minWidth: 100,
	            closeAction: "close",
	            plain: true,
	            iconCls: C.iconCls ? C.iconCls: "m_msgwin",
	            title: C.title,
	            modal: true,
	            //draggable: C.draggable == false ? false: true,
	            draggable: true,
	            //resizable: C.resizable ? true: false,
	            resizable: true,
	            maximizable: C.maximizable ? true: false,
	            minimizable: C.minimizable ? true: false,
	            shim: false,
	            animCollapse: false,
	            constrainHeader: true,
	            minimize: function(F) {
	                var D = this.viewData;
	                if (D) {
	                    this.tbar.dom.style.display = "";
	                    this.setSize(D.width, D.height);
	                    this.setPosition(D.pos[0], D.pos[1]);
	                    delete this.viewData
	                } else {
	                    this.tbar.dom.style.display = "none";
	                    var E = this.getSize();
	                    var G = this.getPosition();
	                    this.setWidth(255);
	                    this.setHeight(30);
	                    this.setPosition(0, 0);
	                    this.viewData = JFUI.apply({
	                        pos: G
	                    },
	                    E)
	                }
	            },
	            items: [{
	                region: "center",
	                border: false,
	                html: "<iframe id='" + A + "_iframe' width='100%' height='100%' frameborder='0' src='" + C.url + "'></iframe>"
	            }],
	            listeners: {
	                hide: function() {
	                    C.callBack ? C.callBack(this.closeParam) : ""
	                },
	                beforeclose: function() {
	                    return C.beforeClose ? C.beforeClose(this.closeParam) : true
	                }
	            }
	        });
			dialog.show();
		},
		ajax : function(data) {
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
}