var chart_hdfsdiskDom = document.getElementById("chart_hdfsdisk");
var chart_hdfsdiskC = echarts.init(chart_hdfsdiskDom);

initChart_hdfsdiskCOption();

function initChart_hdfsdiskCOption(){
	chart_hdfsdiskC.setOption({
	    title : {
	        text: 'HDFS磁盘使用'
	    },
	    tooltip : {
	        trigger: 'item',
	        formatter: "{a} <br/>{b} : {c} ({d}%)"
	    },
	    legend: {
	        data: ['DFS','非DFS','剩余']
	    },
	    series : [
	        {
	            name: 'HDFS磁盘使用',
	            type: 'pie',
	            radius : '55%',
	            center: ['50%', '60%'],
	            data:[
	                {value:[[],'G'], name:'DFS'},
	                {value:[[],'G'], name:'非DFS'},
	                {value:[[],'G'], name:'剩余'}
	            ],
	            itemStyle: {
	                emphasis: {
	                    shadowBlur: 10,
	                    shadowOffsetX: 0,
	                    shadowColor: 'rgba(0, 0, 0, 0.5)'
	                }
	            },
	            label:{
	                show:true,
	                position:"outside",
	                formatter: '{b}: {@[0]}{@[1]}({d}%)'
	            }
	        }
	    ],
	    color:["red","black",'green']
	},true);
	
	getHDFSDisk();
}

function setChart_hdfsdiskCOption(t_data){
	var oldOption = chart_hdfsdiskC.getOption();
	//填充数据
	
	
	oldOption.series[0].data[0].value[0] = t_data[0];
	oldOption.series[0].data[1].value[0] = t_data[1];
	oldOption.series[0].data[2].value[0] = t_data[2];
	chart_hdfsdiskC.setOption(oldOption);
}

function getHDFSDisk(){
	chart_hdfsdiskC.showLoading();
	var data = {
			reqType:'getIndMon',
			system:'Ambari',
			reqUrl:'/hosts/store01.hdp/host_components/NAMENODE?fields=metrics/dfs/FSNamesystem'
	};
	$.ajax({
		url:commonJs.getRootPath()+'/IndicatorServlet.svt',
		type:'post',
		//contentType: 'application/json',
	    dataType: 'text',
	    cache:false,
	    data:data,
		success:function(result){
			chart_hdfsdiskC.hideLoading();
			var obj = JSON.parse(result);
	        if(obj.retCode=='500'){
	        	var a = 0;
	        }else{
	        	var datas = JSON.parse(obj.retData.retData);
	        	if(!datas.metrics){//获取数据失败，重新获取
	        		getHDFSDisk();
	        		return;
	        	}
	        	var info = datas.metrics.dfs.FSNamesystem;
	        	var param = [info.CapacityUsedGB,
	        	             (parseInt(info.CapacityTotalGB)-parseInt(info.CapacityRemainingGB)-parseInt(info.CapacityUsedGB)),
	        	             info.CapacityRemainingGB];
	        	setChart_hdfsdiskCOption(param);
	        }
		}
	});
}

