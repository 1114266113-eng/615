  Date.prototype.format = function(fmt) { 
			    var o = { 
			       "M+" : this.getMonth()+1,                 //月份 
			       "d+" : this.getDate(),                    //日 
			       "h+" : this.getHours(),                   //小时 
			       "m+" : this.getMinutes(),                 //分 
			       "s+" : this.getSeconds(),                 //秒 
			       "q+" : Math.floor((this.getMonth()+3)/3), //季度 
			       "S"  : this.getMilliseconds()             //毫秒 
			   }; 
			   if(/(y+)/.test(fmt)) {
			           fmt=fmt.replace(RegExp.$1, (this.getFullYear()+"").substr(4 - RegExp.$1.length)); 
			   }
			    for(var k in o) {
			       if(new RegExp("("+ k +")").test(fmt)){
			            fmt = fmt.replace(RegExp.$1, (RegExp.$1.length==1) ? (o[k]) : (("00"+ o[k]).substr((""+ o[k]).length)));
			        }
			    }
			   return fmt; 
			}   ; 
   
var commonJs = {

	getRootPath : function() {
		// 获取当前网址，如： http://localhost:8083/uimcardprj/share/meun.jsp
		var curWwwPath = window.document.location.href;
		// 获取主机地址之后的目录，如： uimcardprj/share/meun.jsp
		var pathName = window.document.location.pathname;
		var pos = curWwwPath.indexOf(pathName);
		// 获取主机地址，如： http://localhost:8083
		var localhostPaht = curWwwPath.substring(0, pos);
		// 获取带"/"的项目名，如：/uimcardprj
		var projectName = pathName.substring(0,
				pathName.substr(1).indexOf('/') + 1);
		return (localhostPaht + projectName);
	}
,
	currentDate : function() {
		var date = new Date();
	    return date.format("yyyy-MM-dd");
	}
,	
	nextMonth : function() {
		var date = new Date();
		date.setMonth(date.getMonth()+1);
		return date.format("yyyy-MM-dd");
	}
,	
	lastMonth : function() {
		var date = new Date();
		date.setMonth(date.getMonth()-1);
		return date.format("yyyy-MM-dd");
	}
,	
	isValidDate : function (DateStr)   
	{   
	  var regex = /^\d{4}-\d{2}-\d{2}$/
	  if (regex.test(DateStr)) {
		  return true;
	  } else {
		  alert("日期格式验证失败。必须是： yyyy-MM-dd")
		  return false;
	  }
	}   
,
	isbigger(start,end) {
		return new Date(start) < new Date(end);
	}
,
//格式化长的数字
	formatBigNum(num){
		if(!num||num==''){
			return '0';
		}
		var resuNum = "";
		if(num.length > 4){
			resuNum = ' 万 '+ num.substring(num.length-4);
			if(num.length > 8){
				resuNum = num.substring(0,num.length-8) + ' 亿 '+ num.substring(num.length-8,num.length-4) + resuNum;
			}else{
				resuNum = num.substring(0,num.length-4) + resuNum;
			}
		}else{
			resuNum = num;
		}
		return resuNum;
	}

}