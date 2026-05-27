var chart_dicornDom = document.getElementById("chart_dicorn");
var chart_dicornC = echarts.init(chart_dicornDom);

initChart_dicornC();


function initChart_dicornC(){
	chart_dicornC.setOption({
	    title:{
	      text : '采集定时情况'
	    },
	    xAxis: {
	        name:'时间',
	        type:'time'
	    },
	    yAxis: {
	        name:'个数'
	    },
	    legend: {
	        data:['结构化数据采集任务','半结构化数据采集任务','非结构化数据采集任务']
	    },
	    tooltip : {
	        trigger: 'axis',
	        formatter : function (params) {
	            var msg = '';
	            var dateValue = '';
	            var count = 0;
	            for(var i = 0;i<params.length;i++){
	                if(dateValue == ''){
	                    dateValue = params[i].axisValue;
	                }
	                if(dateValue!='' && dateValue!= params[i].data[0]){//解决图表的bug问题
	                    continue;
	                }
	                msg = msg + '任务类型：'+params[i].seriesName+'</br>' +
	                    '任务个数：' + params[i].value[1]+'</br>----------</br>';
	                count = count + parseInt(params[i].value[1]);
	            }
	            var date = new Date(dateValue);
	            data ='时间：'+ date.getFullYear() + '-'
	                + (date.getMonth() + 1) + '-'
	                + date.getDate() + ' '
	                + date.getHours() + ':'
	                + date.getMinutes() + ':'
	                + date.getSeconds();
	            return data +'</br>----------</br>'+ msg + '任务总数：'+count;
	        }
	    },
	    dataZoom: {
	        show: true,
	        start : 0
	    },
	    series: [{
	        name:'结构化数据采集任务',
	        symbolSize: 10,
	        data: [],
	        type: 'scatter'
	    },{
	        name:'半结构化数据采集任务',
	        symbolSize: 10,
	        data: [],
	        type: 'scatter'
	    }, {
	        name: '非结构化数据采集任务',
	        symbolSize: 10,
	        data: [],
	        type: 'scatter'
	    }]
	},true);
	
	getDiCron();
}

function setChart_dicornC(t_datas){
	var oldOption = chart_dicornC.getOption();
	//填充数据
	
	oldOption.series[0].data = t_datas.sdCronNumByDay;
	oldOption.series[1].data = t_datas.ssdCronNumByDay;
	oldOption.series[2].data = t_datas.usdCronNumByDay;
	chart_dicornC.setOption(oldOption);
}

function getDiCron(){
	chart_dicornC.showLoading();
	var data = {
			reqType:'getTaskCron'
	};
	$.ajax({
		url:commonJs.getRootPath()+'/IndicatorServlet.svt',
		type:'post',
		//contentType: 'application/json',
	   dataType: "text",
	   data:data,
		success:function(result){
			chart_dicornC.hideLoading();
			var obj = JSON.parse(result);
	        if(obj.retCode=="500"){
	        	var a = 0;
	        }else{ 
	        	var numData = obj.retData;
	        	setChart_dicornC(numData);
	        }
		}
	}); 
}
