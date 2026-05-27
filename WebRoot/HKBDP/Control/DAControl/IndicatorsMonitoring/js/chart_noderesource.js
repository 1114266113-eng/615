var panel6dom = document.getElementById("panel6");
var chartObj = {};
var hostsMsg = [];
var ipMsg = [];
var flushFlag = {};
function createCharts(){
	for(var i=0;i<hostsMsg.length;i++){
	    var obj = document.createElement("div");
	    obj.setAttribute("id","objid_"+hostsMsg[i]);
	    obj.setAttribute("style","width: 800px;height: 400px;float: left");
	    obj.setAttribute("name","sourceName");
	    panel6dom.appendChild(obj);
	    var myChart = echarts.init(obj);
	    defaultOption.title.text = hostsMsg[i]+'('+ipMsg[i]+')';
	    //defaultOption.title.subtext = ipMsg[i];
	    myChart.setOption(defaultOption);
	    myChart.group = 'group1';
	    myChart.on('finished', function () {
	    	
	    	//console.log(this._dom.getAttribute('id')+'加载完毕');
	    	delete flushFlag[this._dom.getAttribute('id')];
	    });
	    
	    chartObj[hostsMsg[i]] = myChart;
	}
	echarts.connect('group1');
}

var defaultOption = {
	title:{
		text : ''
	},
    legend: {
        data: ['cpu','内存','磁盘']
    },
    xAxis: {
    	type: 'category',
    	data: [],
    	name : '时间'
    },
    yAxis: {
	    type : 'value',
	    name : '占比（%）'
	},
	series: [{
			name:'cpu',
			data: [],
			type: 'line',
			symbolSize:1
		},{
			name:'内存',
			data: [],
			type: 'line',
			symbolSize:1
		},{
			name:'磁盘',
			data: [],
			type: 'line',
			symbolSize:1
		}
	],
	tooltip : {
		trigger: 'axis',
		formatter : function (params) {
			var msg = '';
			var dateValue = '';
			for(var i = 0;i<params.length;i++){
				if(dateValue == ''){
					dateValue = params[i].axisValue;
				}
				msg = msg + params[i].seriesName+' : '+params[i].value+'%</br>'
			}
			var date = new Date(dateValue);
			data = date.getFullYear() + '-'
				+ (date.getMonth() + 1) + '-'
				+ date.getDate() + ' '
				+ date.getHours() + ':'
				+ date.getMinutes() + ':'
				+ date.getSeconds();
			return data +'</br>----------</br>'+ msg;
		}
	}	 
}
getHosts();
/**
 * 获取所有主机信息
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
	        	for(var i=0;i<datas.items.length;i++){
	        		var hostMessage = datas.items[i].Hosts;
	        		
	        		hostsMsg[i] = hostMessage.host_name;
	        		ipMsg[i] = hostMessage.ip;
	        	}
	        	createCharts();
	        	getEveryHostMsg();
	        }
		}
	});
}

function getEveryHostMsg(){
	//对每一个host都请求其资源情况
	//每3秒执行一次
	var timer = setInterval(function(){
		//console.log('尝试执行。。。');
		for(var j=0;j<hostsMsg.length;j++){
			if(flushFlag['objid_'+hostsMsg[j]]){
				//console.log('objid_'+hostsMsg[j]+'正在渲染。。。返回。。。');
				continue;
			}
			//console.log('objid_'+hostsMsg[j]+'开始执行。。。');
			flushFlag['objid_'+hostsMsg[j]] = '0';
			getHostResource(hostsMsg[j]);
		}
	},3000);
}

function setOption(myChat,data){
	
	 var date = new Date();
     dateV = date.getFullYear() + '-'
         + (date.getMonth() + 1) + '-'
         + date.getDate() + ' '
         + date.getHours() + ':'
         + date.getMinutes() + ':'
         + date.getSeconds();
     
     //判断图表是否已存在，若存在则直接设置数据
     var oldOption = myChat.getOption();
	if(!oldOption.series[0].data[0] && oldOption.series[0].data[0]!=0){
		oldOption.series[0].data = [];
	}
	if(!oldOption.series[1].data[0] && oldOption.series[1].data[0]!=0){
		oldOption.series[1].data = [];		 
	}
	if(!oldOption.series[2].data[0] && oldOption.series[2].data[0]!=0){
		oldOption.series[2].data = []; 
	}
	 if(data[2] < 0){
		 if(oldOption.series[0].data.length == 0){
			 data[2] = 0;
		 }else{
			 data[2] = oldOption.series[0].data[oldOption.series[0].data.length-1];
		 }
	 }
	 if(data[3] <0){
		 if(oldOption.series[1].data.length == 0){
			 data[3] = 0;
		 }else{
			 data[3] = oldOption.series[1].data[oldOption.series[1].data.length-1];
		 }
	 }
	 if(data[4] <0){
		 if(oldOption.series[2].data.length == 0){
			 data[4] = 0;
		 }else{
			 data[4] = oldOption.series[2].data[oldOption.series[2].data.length-1];
		 } 
	 }
	 if(oldOption.xAxis[0].data.length>150){
		 oldOption.xAxis[0].data.shift();
		 oldOption.xAxis[0].data.push(dateV);
		 oldOption.series[0].data.shift();
		 oldOption.series[0].data.push(data[2]);
		 oldOption.series[1].data.shift();
		 oldOption.series[1].data.push(data[3]);
		 oldOption.series[2].data.shift();
		 oldOption.series[2].data.push(data[4]);
	 }
	 oldOption.xAxis[0].data.push(dateV);
	 oldOption.series[0].data.push(data[2]);
	 oldOption.series[1].data.push(data[3]);
	 oldOption.series[2].data.push(data[4]);
	 myChat.setOption(oldOption);
     
     //myChat.getOption()
     
}

/**
 * 获取主机资源信息
 * @param hostName
 */
function getHostResource(hostName,hostIp){
	var data = {
			reqType:'getIndMon',
			system:'Ambari',
			reqUrl:'/hosts/'+hostName+'?fields=metrics/disk,metrics/cpu,metrics/memory,Hosts/ip'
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
//	        	if(document.getElementsByName('sourceName').length==0){
//	        		createCharts();
//	        	}
	        	
	        	setOption(chartObj[hostName],createInformation(datas));
	        	
	        }
		}
	});
}


function createInformation(datas){
	var cpuAcc;
	var diskAcc;
	var memoryAcc;
	if(!datas.metrics||!datas.metrics.cpu){
		cpuAcc = -1;
	}else{
		cpuAcc = (100.00 - parseFloat(datas.metrics.cpu.cpu_idle)).toFixed(2);
	}
	if(!datas.metrics||!datas.metrics.disk){
		diskAcc = -1;
	}else{
		diskAcc = ((parseFloat(datas.metrics.disk.disk_total) - parseFloat(datas.metrics.disk.disk_free))/parseFloat(datas.metrics.disk.disk_total))*100;
	}
	if(!datas.metrics||!datas.metrics.memory){
		memoryAcc = -1;
	}else{
		memoryAcc = ((parseFloat(datas.metrics.memory.mem_total) - parseFloat(datas.metrics.memory.mem_free))/parseFloat(datas.metrics.memory.mem_total))*100;
	}
	
	var resourceInformation = [datas.Hosts.host_name,datas.Hosts.ip,cpuAcc,Number(memoryAcc).toFixed(2),Number(diskAcc).toFixed(2)];
	//console.info(resourceInformation);
	return resourceInformation;
}




