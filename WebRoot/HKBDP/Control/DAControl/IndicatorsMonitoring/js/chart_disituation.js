var chart_disituation_selectDom = document.getElementById("chart_disituation_latitude");

//chart_disituation_selectDom.onchange = changeLatitude();
var chart_disituationDom = document.getElementById("chart_disituation");
var chart_disituationC = echarts.init(chart_disituationDom);

//chart_disituationC.on('finished', function () {
//	//图加载完成
//	//判断是否有数据
//	if(chart_disituationC.getOption().series[0].data.length == 0){//若还没有数据
//		getDisituation();
//	}
//	
//});


initChart_disituationC();

function changeLatitude(){
	var index = chart_disituation_selectDom.selectedIndex;
	var sele = chart_disituation_selectDom.options;
    if(index > 0){
    	var param = sele[index].value;
    	getDisituation(param);
    }
}

/**
 * 初始化图表
 */
function initChart_disituationC(){
	chart_disituationC.setOption({
	    color: ['#3398DB'],
	    title:{
	      text:'数据采集情况(业务系统)'
	    },
	    tooltip : {
	        trigger: 'axis',
	        axisPointer : {            // 坐标轴指示器，坐标轴触发有效
	            type : 'shadow'        // 默认为直线，可选为：'line' | 'shadow'
	        }
	    },
	    xAxis : [
	        {
	            type : 'category',
	            name:'系统名称',
	            data : [],
	            axisTick: {
	                alignWithLabel: true
	            },
	            axisLabel :{
	                interval:0,
	                rotate:10
	            }
	        }
	    ],
	    yAxis : [
	        {
	            name : '采集表的数量',
	            type : 'value'
	        }
	    ],
	    series : [
	        {
	            name:'采集表的数量',
	            type:'bar',
	            barWidth: '60%',
	            data:[]
	        }
	    ]
	},true);
	
	getDisituation('0');
}

/**
 * 填充数据
 * @param t_data
 */
function setChart_disituationC(t_data){
	var oldOption = chart_disituationC.getOption();
	//填充数据
	
	oldOption.xAxis[0].data = t_data.systemNameArray;
	oldOption.series[0].data = t_data.countArray;
	
	chart_disituationC.setOption(oldOption);

}

/**
 * 请求数据
 */
function getDisituation(params){
	chart_disituationC.showLoading();
	var data = {
			reqType:'getDisituation',
			system : params
	};
	$.ajax({
		url:commonJs.getRootPath()+'/IndicatorServlet.svt',
		type:'post',
		//contentType: 'application/json',
	   dataType: "text",
	   data:data,
		success:function(result){
			chart_disituationC.hideLoading();
			var obj = JSON.parse(result);
	        if(obj.retCode=="500"){
	        	var a = 0;
	        }else{ 
	        	var numData = obj.retData;
	        	
	        	setChart_disituationC(numData);
	        }
		}
	}); 
}