var chart_activenodeDom = document.getElementById("chart_activenode");
var chart_activenodeC = echarts.init(chart_activenodeDom);

initChart_activenodeCOption()

function initChart_activenodeCOption(){
	chart_activenodeC.setOption({
	    title : {
	        text: '活跃节点数（个）'
	    },
	    tooltip : {
	        trigger: 'item',
	        formatter: "{a} <br/>{b} : {c} ({d}%)"
	    },
	    legend: {
	        data: ['正常','不正常']
	    },
	    series : [
	        {
	            name: '活跃节点数',
	            type: 'pie',
	            radius : '55%',
	            center: ['50%', '60%'],
	            data:[
	                {value:[], name:'正常'},
	                {value:[], name:'不正常'}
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
	                position:"inside",
	                formatter: '{b}: {c}个'
	            }
	        }
	    ],
	    color:["green","red"]
	},true);
	
	getActiveNode();
}

function setChart_activenodeCOption(t_data){
	var oldOption = chart_activenodeC.getOption();
	//填充数据
	
	
	oldOption.series[0].data[0].value = t_data[0];
	oldOption.series[0].data[1].value = t_data[1];
	chart_activenodeC.setOption(oldOption);
}


function getActiveNode(){
	chart_activenodeC.showLoading();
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
			chart_activenodeC.hideLoading();
			var obj = JSON.parse(result);
	        if(obj.retCode=='500'){
	        	var a = 0;
	        }else{
	        	var datas = JSON.parse(obj.retData.retData);
	        	var param = [datas.Clusters.health_report['Host/host_state/HEALTHY'],datas.Clusters.health_report['Host/host_state/UNHEALTHY']];
	        	//console.info(datas.Clusters.health_report['Host/host_state/HEALTHY']);
	        	setChart_activenodeCOption(param);
	        }
		}
	});
}