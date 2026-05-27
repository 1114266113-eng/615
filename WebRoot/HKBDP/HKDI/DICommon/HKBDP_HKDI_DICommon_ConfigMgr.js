$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKBDP_HKDI_DICommon_ConfigMgr = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Ran
	//创建时间：2017-09-19 09:56:23
	//描述：
	ConfigMgr:function(configName,callBack){
		var dynamicJson = "";

		dynamicJson = HKBDP_HKFrame_Common_CommonPage_CommonUtils.assembleDynamicPara(
			"0",
			"com.sunsheen.hkbp.gbdcommon.tools.ConfigMgr.getConfigInfo",
			"java",
			{data:configName}
		);
		HKBDP_HKFrame_Common_CommonPage_CommonUtils.dynamicInvokedSimple(
			{},
			dynamicJson,
			callBack
		);

		return;
	}
,
}
