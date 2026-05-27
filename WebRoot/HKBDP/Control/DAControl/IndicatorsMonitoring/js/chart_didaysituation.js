var chart_didaysituationDom = document.getElementById("chart_didaysituation");
var chart_didaysituationC = echarts.init(chart_didaysituationDom);

initChart_didaysituationC();

/**
 * 初始化
 */
function initChart_didaysituationC(){
	chart_didaysituationC.setOption({
	    title: {
	      text : '日采集情况'
	    },
	    tooltip : {
	        trigger: 'axis',
	        axisPointer : {            // 坐标轴指示器，坐标轴触发有效
	            type : 'shadow'        // 默认为直线，可选为：'line' | 'shadow'
	        }
	    },
	    xAxis: {
	        name:'日期',
	        type: 'category',
	        data: []
	    },
	    yAxis: {
	        name:'表个数',
	        type: 'value'
	    },
	    legend: {
	        data:['增量','全量','总数']
	    },
	    series: [{
	        name: '增量',
	        data: [],
	        type: 'line'
	    },{
	        name: '全量',
	        data: [],
	        type: 'line'
	    },{
	        name: '总数',
	        data: [],
	        type: 'line'
	    }]
	},true);
	
	getDiDaySituation();
}

function setChart_didaysituationC(t_data){
	var oldOption = chart_didaysituationC.getOption();
	//填充数据
	
	oldOption.xAxis[0].data = t_data.datasDayList;
	oldOption.series[0].data = t_data.datasDayCountYList;
	oldOption.series[1].data = t_data.datasDayCountNList;
	oldOption.series[2].data = t_data.datasDayCountALLList;
	chart_didaysituationC.setOption(oldOption);
}

function getDiDaySituation(){
	chart_didaysituationC.showLoading();
	var data = {
			reqType:'getDiDaySituation'
	};
	$.ajax({
		url:commonJs.getRootPath()+'/IndicatorServlet.svt',
		type:'post',
		//contentType: 'application/json',
	   dataType: "text",
	   data:data,
		success:function(result){
			chart_didaysituationC.hideLoading();
			var obj = JSON.parse(result);
	        if(obj.retCode=="500"){
	        	var a = 0;
	        }else{ 
	        	var numData = obj.retData;
	        	
	        	setChart_didaysituationC(numData);
	        }
		}
	}); 
}
