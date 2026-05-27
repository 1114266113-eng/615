package com.sunsheen.hkbdp.hkdshare.servicetest.webservice.call;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;


import com.sunsheen.jfids.util.CommonUtil;
//服务接口调用入库
public class WebServiceDo {
		public void  wsDo(){
			WebServiceCall wsc = CommonUtil.getServiceFromScaDomain("wsCallCompositeJ_comwsCall", WebServiceCall.class);
			Map m=new HashMap();
			//服务id
			m.put("sid", "FFC2DB3B6CD5A3A3");
			//资料集id
			m.put("cid", "6786059A267BC5C215F9D3D03AF88CC4");
			//用户
			m.put("uid", "10001");
			m.put("pwd", "33814ACC0B1");
			//sql信息拼装加传递
			ArrayList<HashMap<String,Object>> list=new ArrayList<HashMap<String,Object>>();
			HashMap map=new HashMap();
			map.put("data", "text,ts_model_id,width,height,url,grade,sequence");
			map.put("data_item", "");
			map.put("usename", "analysisElements");
			map.put("dataAnalysis", "01");
			list.add(map);
			map=new HashMap();
			map.put("data", "ts_model");
			map.put("data_item", "");
			map.put("usename", "analysisDatacodes");
			map.put("dataAnalysis", "02");
			list.add(map);
			map=new HashMap();
			map.put("data", "1");
			map.put("data_item", "1");
			map.put("usename", "analysisEqual");
			map.put("dataAnalysis", "03");
			list.add(map);
			System.out.println("map==="+list);
//			ServiceAnalysis sa=new ServiceAnalysis();
//			m.put("sql", sa.analysisControl(list).get("retmsg"));
			//返回格式
			m.put("ctType", "array");
			//是否是服务测试
			m.put("isTest", "F");
			//wsc.call(m);
			System.out.println("do============="+wsc.call(m).get("retmsg"));
		}
}
