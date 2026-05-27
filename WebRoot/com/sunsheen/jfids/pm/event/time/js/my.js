/**
 * Created by huaicheng151201@163.com on 2016/1/15.
 */
function getWindowId() {
        try {
            var A = window.frameElement;
            if (A) {
                var D = A.id;
                var B = D.substring(0, D.lastIndexOf("_"));               
                return B
            }
        } catch (C) {}
        return null 
}
//页面间传值函数
function getDialogData(){
	var p = window.parent;
    var winId = getWindowId();
	return p.$$(winId).data;
}
//以上为公司平台模块函数
$(function(){
    var tabsIndex = 0,tabLength,radioSum;
    radioSum = $("#from>div").eq(tabsIndex).children("div").size()-1;
    /** 参数说明：
     /** tabsIndex   表示当前激活的选项卡索引
     /*  tabLength   表示当前所激活选项卡下选中的行索引
     /*  radioSum    表示当前选项卡总共有几个选项
     **/
    //操作选项卡切换函数
    $(".tabTit li").click(function(){
        tabsIndex = $(this).index();
        radioSum = $("#from>div").eq(tabsIndex).children("div").size()-1;
        cardChange(tabsIndex);
    });
    function cardChange(tabsIndex){
        $(".tabTit a").removeClass();
        $(".tabTit>li").eq(tabsIndex).find("a").addClass("active");
        $("#from>div").removeClass().eq(tabsIndex).addClass("show");
    }
    /*****  以下为取值赋值输出函数块  *****/
    //同一选项卡中选用不同设置类型时函数
    $("input[type='radio'] ").change(function(){
        getNumber(this);
        getFromValue();
        if((tabLength == radioSum) && (tabsIndex != 6)){
            getCheckedValue();
        }
    });
    //选中行号
    function getNumber(dom){
        tabLength = $(dom).parent().index();//选项卡中对应的radio序号
    }
    //输入框点击up、down按钮时触发函数
    $(".up").unbind("click").click(function(){
        getNumber($(this).parent());
        up(this);
    });
    $(".down").unbind("click").click(function(){
        getNumber($(this).parent());
        down(this);
    })
    //增1事件函数
    function up(up){
        $(up).parent().parent().find("input[type='radio']").attr("checked","checked");
        var max = Number($(up).parent().find("input").attr("max"));
        var starVal = Number($(up).parent().find("input").val());
        starVal++;
        if(starVal>max){
            alert("已达到最大值！");
            starVal = max;
        }
        $(up).parent().find("input").val(starVal);
        tabLength != radioSum && getFromValue();
        tabsIndex == 6 && getFromValue();
    }
    //减1事件函数
    function down(down){
        $(down).parent().parent().find("input[type='radio']").attr("checked","checked");
        var min = $(down).parent().find("input").attr("min");
        var endVal = $(down).parent().find("input").val();
        endVal--;
        if(endVal<min){
            alert("已达到最小值！");
            endVal = min;
        }
        $(down).parent().find("input").val(endVal);
        tabLength != radioSum && getFromValue();
        tabsIndex == 6 && getFromValue();
    }
    //**>>获取#from中的所有值放入表达字段中函数
    //输入框函数
    function getFromValue(){
        var tar = $("#from>div").eq(tabsIndex).find("div").eq(tabLength);
        var tarText = tar.find("input[type='text']");
        if(tarText){
            for(var i = 0,item = [];i<tarText.size();i++){
                item.push(tarText.eq(i).val());
            }
            if(tabsIndex == 5 && tabLength == 4){//单位拼接
               item[0]+="L";
            }
            if(tabsIndex == 3 && tabLength == 4){//单位拼接
                item[0]+="W";
            }
            //输入框手动输入失去焦点时函数
            tarText.blur(function(){
                $.each(tarText,function(i,n){
                    (tarText.eq(i).val() > tarText.attr("max")) && (tarText.eq(i).val(tarText.attr("max")));
                })
                getFromValue();
            })
        }
        if(tabsIndex == 6 && tabLength == 1){
            var item = ["*"];
        };
        valueChange(item);
    }
    //选取复选框函数
    function getCheckedValue(){
        var tabs = $("#from>div").eq(tabsIndex).children().eq(tabLength);
        var checkBoxs = tabs.find("input[type!='radio']");
        var item = ["?"];
		//首次自动获取选中
        function getStartValue(){
            var checkeds = tabs.find("input:checked");
			if(checkeds.size()>1){
				item = [];
				$.each(checkeds,function(i){
					if(i > 0){
						item.push(checkeds.eq(i).val());
					}
				})
			}
            tabLength == radioSum && valueChange(item);
        };
        getStartValue();
        checkBoxs.click(function(){
            getStartValue();
        });
    }
    //反向预设值为最后一项checkbox时的单击监控
    $("#from>div>div").find("input[type='checkbox']").click(function(){
        if($(this).parent().parent().find("input[type='radio']:checked").size()==1){
            getNumber($(this).parent());
            getCheckedValue();
        }
    });
    //任何一值改变时。插入对应的单元格中
    function valueChange(item){
        tabLength == 0 && tabsIndex != 6 && (item=["*"]);//初始化、特殊值配
        (tabsIndex == 3 || tabsIndex == 4 || tabsIndex == 5) && tabLength == 1 && (item = ["?"]);
        tabsIndex == 3 && tabLength == 5 && (item = ["L"]);
        tabsIndex == 6 && tabLength == 1 && (item = ["*"]);
        var rules = ",";
        if(tabLength != radioSum){//定义表达式字段单元格内拼接规则并放入到对应得单元格中
            if(tabsIndex != 6){
                if(tabLength == 3 || tabLength == 2){
                    rules = "/";
                }else{
                    rules = "-";
                }
                tabLength == 2  && (tabsIndex == 3 || tabsIndex == 4) && ( rules = "-" );
            }
            tabsIndex == 5 && tabLength == 3 && (rules = "#");

        }
        //tabsIndex == 3 && tabsIndex == 2 && (rules = "-");
        tabsIndex == 6 && tabLength == radioSum && (rules = "-");
        $("#v_center").find("input").eq(tabsIndex).val(item.join(rules));
        valueCron();
    }
    
  
    //表达式中任何一个值改变时，重新组串到Cron表达式中
    function valueCron(){
        var inputs = $("#v_center").find("input");
        for(var i = 0,arr=[];i<inputs.size();i++){
            arr.push(inputs.eq(i).val());
        }
        $("#cron").val(arr.join(" "));
        //单击保存
        $("#save").click(function(){
            //localStorage.setItem("regVal",arr.join(" "));         
           // if(confirm("数据调配成功,是否前往保存？")){
            	//ajaxFun($("#cron").val());
            	 var B = getWindowId();
            	 var C = top.TOPWIN.$$(B);
                 C.close([{key:"cron",name:"时间事件表达式",value:$("#cron").val()}]);
             //}
        })
    }
    
    //发起Ajax请求
    function ajaxFun(regData){
    	var DateVal = getDialogData();
    	var Date = "";
    	if(DateVal != undefined){
    		var regContent = DateVal.content;
    		if((regContent != regData) && regData){regContent = regData}
    		Date = "{id:'"+DateVal.id+"',content:'"+regContent+"'}";
    	}else{
    		Date ="{id:null,content:'"+regData+"'}"
    	}
        $.ajax({
            type : "post",
            url : "http://localhost:8888/Quartz/api/rest/event/file",
            dataType : "json",
            data : {"data":Date},
            success : function(){
               
            }
        })
    }
    
})

/**
 * 以下为数据库数据映射到page的控制输出！
 */
$(function(){
	//页面传过来的值
	var dataJson = getDialogData();
	//debugger;
    var Data = [];
    //Data = ["2-3","0/1","1,2,3","1W","?","5L","2013-2014"];//长度(国定值)为7的数组
    Data = dataJson.content.split(" ");
    var setToPage = {
        cron : $("#cron"),
        v_center : $("#v_center"),
        from : $("#from"),
        setStart : function(data){
            this.setToTable(data);
            this.setToFrom(data);
        },
        setToTable : function(data){
            this.cron.val(data.join(" "));
            var inputs = this.v_center.find("input");
            $.each(inputs,function(i){
                inputs.eq(i).val(data[i]);
            })
        },
        setToFrom : function(data){
            this.setToSecond(data[0]);
            this.setToMinute(data[1]);
            this.setToHour(data[2]);
            this.setToDay(data[3]);
            this.setToMonth(data[4]);
            this.setToWeek(data[5]);
            this.setToYear(data[6]);
        },
        keySearch : function(data){
            if(data.indexOf("*") != -1){
                return "*";
            }else if(data.indexOf("-") !=-1 ){
                return "-";
            }else if(data.indexOf("/") !=-1 ){
                return "/";
            }else if(data.indexOf("#") !=-1 ){
                return "#";
            }else if(data.indexOf(",") !=-1 ){
                return ",";
            }else if(data.indexOf("?") !=-1 ){
                return "?";
            }else if(data.indexOf("L") !=-1 ){
                return "L";
            }else if(data.indexOf("W") !=-1 ){
                return "W";
            }else{
            	return ",";//对于特殊的只有一个纯数字(没有其他任何符号，如2或12等)的情况下，判断为属于checkbox所选 
            }
        },
        setToSecond : function(data){
            var key = this.keySearch(data);
            switch (key){
                case "-" : this.setInputsVel(0,1,key,data);break;
                case "/" : this.setInputsVel(0,2,key,data);break;
                case "," : this.setCheckBox(0,data);break;
            }
        },
        setToMinute : function(data){
            var key = this.keySearch(data);
            switch (key){
                case "-" : this.setInputsVel(1,1,key,data);break;
                case "/" : this.setInputsVel(1,2,key,data);break;
                case "," : this.setCheckBox(1,data);break;
            }
        },
        setToHour : function(data){
            var key = this.keySearch(data);
            switch (key){
                case "-" : this.setInputsVel(2,1,key,data);break;
                case "/" : this.setInputsVel(2,2,key,data);break;
                case "," : this.setCheckBox(2,data);break;
            }
        },
        setToDay : function(data){
            var key = this.keySearch(data);
            switch (key){
                case "?" : this.setInputsVel(3,1,key,data);break;
                case "-" : this.setInputsVel(3,2,key,data);break;
                case "/" : this.setInputsVel(3,3,key,data);break;
                case "W" : this.setInputsVel(3,4,key,data);break;
                case "L" : this.setInputsVel(3,5,key,data);break;
                case "," : this.setCheckBox(3,data);break;
            }
        },
        setToMonth : function(data){
            var key = this.keySearch(data);
            switch (key){
                case "?" : this.setInputsVel(4,1,key,data);break;
                case "-" : this.setInputsVel(4,2,key,data);break;
                case "/" : this.setInputsVel(4,3,key,data);break;
                case "," : this.setCheckBox(4,data);break;
            }
        },
        setToWeek : function(data){
            var key = this.keySearch(data);
            switch (key){
                case "?" : this.setInputsVel(5,1,key,data);break;
                case "-" : this.setInputsVel(5,2,key,data);break;
                case "#" : this.setInputsVel(5,3,key,data);break;
                case "L" : this.setInputsVel(5,4,key,data);break;
                case "," : this.setCheckBox(5,data);break;
            }
        },
        setToYear : function(data){
            var key = this.keySearch(data);
            switch (key){
                case "*" : this.setInputsVel(6,1,key,data);break;
                case "-" : this.setInputsVel(6,2,key,data);break;
            }
        },
        setInputsVel : function(tabs,row,key,data){
            //参数说明：tabs：第几个选项卡索引值，row：选项卡中被选中的行索引,key：关键字，data：要传入的数据
            if(row!=0){
                var arr = data.split(key);
                var tab = this.from.children("div").eq(tabs);
                tab.children("div").eq(0).children("input[type='radio']").removeAttr("checked");
                var tabRow = tab.children("div").eq(row);
                tabRow.children("input[type='radio']").attr("checked","checked");
                var inputs = tabRow.find("input[type='text']");
                $.each(arr,function(i,n){
                    inputs.eq(i).val(n);
                })
            }
        },
        setCheckBox : function(tabs,data){
            //参数说明：tabs：第几个选项卡索引值，data：要传入的数据
            var arr = data.split(",");
            var tab = this.from.children("div").eq(tabs).children("div")
            var leng = tab.size()-1;
            tab.eq(0).children("input[type='radio']").removeAttr("checked");
            tab.eq(leng).children("input[type='radio']").attr("checked","checked");
            var checkBoxs = tab.eq(leng).find("input[type='checkbox']");
            $.each(checkBoxs,function(i){
                $.each(arr,function(m,n){
                    checkBoxs.eq(i).val() == n && (checkBoxs.eq(i).attr("checked","checked"))
                })
            })
        }
    };
    if(Data.length>0){
        setToPage.setStart(Data);
    }
})