var chart_diruntop10Dom = document.getElementById("chart_diruntop10");
var chart_diruntop10C = echarts.init(chart_diruntop10Dom);

initChart_diruntop10C();

function initChart_diruntop10C(){
	chart_diruntop10C.setOption({
	    title: {
	        text: '采集执行情况(top10)',
	    },
	    tooltip: {
	        trigger: 'item',
	        axisPointer: {
	            type: 'shadow'
	        },
	        formatter : function (params) {
	            var msg = '表名      : '+params.name+'<br/>';
	            msg = msg+'执行分钟数: '+params.data[0]+'<br/>';
	            msg = msg+'数据行数  : '+params.data[2];
	            return msg
	        }
	    },
	    xAxis: {
	        name:'执行时间\n(分钟)',
	        type: 'value',
	        boundaryGap: [0, 0.01]
	    },
	    yAxis: {
	        name:'表名',
	        type: 'category',
	        data: [],
	        inverse : 'true'
	    },
	    series: [
	        {
	            type: 'bar',
	            data: []
	        }
	    ],
	    grid:{
	    	left : '25%'
	    },
	    color :['#66ccff']
	},true);
	
	getRunTop();
}


function setChart_diruntop10C(t_datas){
	var oldOption = chart_diruntop10C.getOption();
	//填充数据
	
	oldOption.yAxis[0].data = t_datas.rescatacodeList;
	oldOption.series[0].data = t_datas.runInfosList;
	chart_diruntop10C.setOption(oldOption);
}

function getRunTop(){
	chart_diruntop10C.showLoading();
	var data = {
			reqType:'getDiRunTop'
	};
	$.ajax({
		url:commonJs.getRootPath()+'/IndicatorServlet.svt',
		type:'post',
		//contentType: 'application/json',
	   dataType: "text",
	   data:data,
		success:function(result){
			chart_diruntop10C.hideLoading();
			
			var obj = JSON.parse(result);
	        if(obj.retCode=="500"){
	        	var a = 0;
	        }else{ 
	        	var numData = obj.retData;
	        	setChart_diruntop10C(numData);
	        }
		}
	}); 
}
