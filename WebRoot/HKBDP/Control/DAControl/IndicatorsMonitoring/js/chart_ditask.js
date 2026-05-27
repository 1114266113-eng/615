var chart_ditaskDom = document.getElementById("chart_ditask");
var chart_ditask = echarts.init(chart_ditaskDom);

initChart_ditask();

function initChart_ditask(){
	chart_ditask.setOption({
	    title: {
	      text : '采集调度情况'
	    },
	    tooltip : {
	        trigger: 'axis',
	        axisPointer : {            // 坐标轴指示器，坐标轴触发有效
	            type : 'shadow'        // 默认为直线，可选为：'line' | 'shadow'
	        }
	    },
	    legend: {
	        data:['成功','异常']
	    },
	    xAxis : [
	        {
	            name:'日期',
	            type : 'category',
	            data : []
	        }
	    ],
	    yAxis : [
	        {
	            name:'个数',
	            type : 'value'
	        }
	    ],
	    series : [
	        {
	            name:'成功',
	            type:'bar',
	            stack: 'state',
	            data:[]
	        },
	        {
	            name:'异常',
	            type:'bar',
	            stack: 'state',
	            data:[]
	        }
	    ],
	    color:['#00A65A', '#F39C12']
	},true);
	
	getDiTask();
}

function setChart_ditask(t_datas){
	var oldOption = chart_ditask.getOption();
	//填充数据
	
	oldOption.xAxis[0].data = t_datas.triggerDayList;
	oldOption.series[0].data = t_datas.triggerDayCountSucList;
	oldOption.series[1].data = t_datas.triggerDayCountFailList;
	chart_ditask.setOption(oldOption);
}


function getDiTask(){
	chart_ditask.showLoading();
	var data = {
			reqType:'getDiTask'
	};
	$.ajax({
		url:commonJs.getRootPath()+'/IndicatorServlet.svt',
		type:'post',
		//contentType: 'application/json',
	   dataType: "text",
	   data:data,
		success:function(result){
			chart_ditask.hideLoading();
			var obj = JSON.parse(result);
	        if(obj.retCode=="500"){
	        	var a = 0;
	        }else{ 
	        	var numData = obj.retData;
	        	
	        	setChart_ditask(numData);
	        }
		}
	}); 
}
