var serverStatesDom = document.getElementById("serverStates");
var controlNames = ['HDFS','YARN','MAPREDUCE2','HIVE','HBASE','ZOOKEEPER','FLUME','KAFKA','SPARK2'];
var htmlString = [];
var controlState = {}; 
var componentsHostsInfo = {};	//节点组件状态
function createServiceList(){
	for(var i = 0;i<controlNames.length;i++){
	    htmlString.push("<div>\n" +
	        "            <div style=\"width : 200px;\">\n" +
	        "                <span class=\"fa fa-check-circle\" style=\"color: "+
	        getState(controlState[controlNames[i]])+"\""+
	        "></span>\n" +
	        "                <span>"+controlNames[i]+"</span>\n" +
	        "                <span id=\""+controlNames[i]+"_detailSpan\" class=\"fa fa-caret-left\" style=\"float: right;cursor:pointer;\" onclick=\"getServiceComponentState('"+controlNames[i]+"')\"></span>\n" +
	        "            </div>\n" +
	        "        </div><div id=\""+controlNames[i]+"_last\" ></div>");
	    //error:fa-warning
	}
	serverStatesDom.innerHTML = htmlString.join("");
}


function getState(name){
	if(name=='STARTED'){
		return '#5ab400';
	}else{
		return '#ff8e00';
	}
}

/**
 * 展示明细
 * @param serverName
 */
function detailMsg(serverName) {
    var classs = document.getElementById(serverName+"_detailSpan").getAttribute("class");
    if(classs.indexOf("fa-caret-left")!=-1){//若没有展开
        var htmlString = ["<div class='componentsDetailDiv'>"];
        htmlString.push("<div class='componentsDetailDivSub'>\n");
        for(let key in componentsHostsInfo){
        	htmlString.push("<div class='hostComponentsClass'>\n");
        	htmlString.push("<span class='componentHostSpan'>"+key+"</span>\n"+createComponentsInfoHtml(key));
        	htmlString.push("</div>\n");
        }
        htmlString.push("</div>");
        document.getElementById(serverName+"_last").innerHTML = htmlString.join("");

        //修改箭头图标

        classs = classs.replace("fa-caret-left","fa-caret-down");
        document.getElementById(serverName+"_detailSpan").setAttribute("class",classs);
    }else{//若已经展开
        document.getElementById(serverName+"_last").innerHTML = "";
        classs = classs.replace("fa-caret-down","fa-caret-left");
        document.getElementById(serverName+"_detailSpan").setAttribute("class",classs);
    }

}

function createComponentsInfoHtml(key){
	var htmlString = "";
	for(var i = 0;i< componentsHostsInfo[key].length;i++){
		htmlString +="<div class='hostComponentsDiv'>"+
    		"<span title='"+componentsHostsInfo[key][i].state+"' class='fa fa-circle' style=\"color: "+getState(componentsHostsInfo[key][i].state)+"\"></span>"+
    		"<span>"+componentsHostsInfo[key][i].componentName+"</span>"+
    		"</div>";
	}
	return htmlString;
}
getServiceList();

/**
 * 根据定义的服务列表获取所有服务
 */
function getServiceList(){
	
	var data = {
			reqType:'getIndMon',
			system:'Ambari',
			reqUrl:'/services?fields=ServiceInfo/state&ServiceInfo/service_name.in('+controlNames.join(',')+')'
	};
	$.ajax({
		url:commonJs.getRootPath()+'/IndicatorServlet.svt',
		type:'post',
		//contentType: 'application/json',
	    dataType: 'text',
	    cache:false,
	    data:data,
		success:function(result){
			var obj = JSON.parse(result);
	        if(obj.retCode=='500'){
	        	var a = 0;
	        }else{
	        	var datas = JSON.parse(obj.retData.retData);
	        	
	        	for(var i=0; i<datas.items.length;i++){
	        		controlState[datas.items[i].ServiceInfo.service_name] = datas.items[i].ServiceInfo.state;
	        	}
	        	createServiceList()
	        }
		}
	});
	
}

/**
 * 获取单个服务组件在各节点的状态
 */
//getServiceComponentState('HDFS');
function getServiceComponentState(serverName){
	var data = {
			reqType:'getIndMon',
			system:'Ambari',
			reqUrl:'/services/'+serverName+'?fields=components/host_components/HostRoles/state,components/host_components/HostRoles/service_name'
	};
	$.ajax({
		url:commonJs.getRootPath()+'/IndicatorServlet.svt',
		type:'post',
		//contentType: 'application/json',
	    dataType: 'text',
	    cache:false,
	    data:data,
		success:function(result){
			var obj = JSON.parse(result);
	        if(obj.retCode=='500'){
	        	var a = 0;
	        }else{
	        	var datas = JSON.parse(obj.retData.retData);
	        	
	        	componentsHostsInfo = {};
	        	for(var i=0;i<datas.components.length;i++){
	        		
	        		for(var j=0;j<datas.components[i].host_components.length;j++){
	        			
	        			var compinfo = datas.components[i].host_components[j].HostRoles;
	        			if(!componentsHostsInfo[compinfo.host_name]){
	        				componentsHostsInfo[compinfo.host_name] = [];
	        			}
	        			componentsHostsInfo[compinfo.host_name].push({
        					'componentName' : datas.components[i].host_components[j].HostRoles.component_name,
    						'state' : datas.components[i].host_components[j].HostRoles.state	
	        			});
		        	}
	        	}
	        	detailMsg(serverName)
	        }
		}
	});
}

function sortFunc(arrayObj){
	
}

/**
 * 获取所有主机
 */
function getHosts(){
	var data = {
			reqType:'getIndMon',
			system:'Ambari',
			reqUrl:'/hosts?fields=Hosts/ip'
	};
	$.ajax({
		url:commonJs.getRootPath()+'/IndicatorServlet.svt',
		type:'post',
		//contentType: 'application/json',
	    dataType: 'text',
	    cache:false,
	    data:data,
		success:function(result){
			var obj = JSON.parse(result);
	        if(obj.retCode=='500'){
	        	var a = 0;
	        }else{
	        	var datas = JSON.parse(obj.retData.retData);
	        }
		}
	});
	
}


function getHealthyHosts(){
	var data = {
			reqType:'getIndMon',
			system:'Ambari',
			reqUrl:'?fields=Clusters/health_report'
	};
	$.ajax({
		url:commonJs.getRootPath()+'/IndicatorServlet.svt',
		type:'post',
		//contentType: 'application/json',
	    dataType: 'text',
	    cache:false,
	    data:data,
		success:function(result){
			var obj = JSON.parse(result);
	        if(obj.retCode=='500'){
	        	var a = 0;
	        }else{
	        	var datas = JSON.parse(obj.retData.retData);
	        	//console.info(datas.Clusters.health_report['Host/host_state/HEALTHY']);
//	        	var healthyMsg = datas.Clusters.health_report;
//	        	var a = JSON.stringify(healthyMsg);
//	        	console.info(JSON.parse(a));
	        }
		}
	});
	
}
function getHostsInfo() {
	var data = {
			reqType:'getIndMon',
			system:'Ambari',
			reqUrl:'/hosts?fields=Hosts/host_state,Hosts/ip'
	};
	$.ajax({
		url:commonJs.getRootPath()+'/IndicatorServlet.svt',
		type:'post',
		//contentType: 'application/json',
	    dataType: 'text',
	    cache:false,
	    data:data,
		success:function(result){
			var obj = JSON.parse(result);
	        if(obj.retCode=='500'){
	        	var a = 0;
	        }else{ 
	        	var datas = JSON.parse(obj.retData.retData);
	        	//var healthy = datas.
	        }
		}
	});
}
