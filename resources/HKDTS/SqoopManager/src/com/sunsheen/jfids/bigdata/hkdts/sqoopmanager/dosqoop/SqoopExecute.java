package com.sunsheen.jfids.bigdata.hkdts.sqoopmanager.dosqoop;

import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.bigdata.sqoop.SqoopUtil;
import com.sunsheen.jfids.system.config.Configs;

@Name("com.sunsheen.jfids.bigdata.hkdts.sqoopmanager.dosqoop.SqoopExecute")
public class SqoopExecute {
	@WebRemote
	public Map<String,Object> doSqoop(Map<String,Object> map){
		Map resultMap = new HashMap();
		Map<String,String> map1 = new HashMap<String,String>();
		map1.put("connect", map.get("connect").toString());
		map1.put("driver", map.get("driver").toString());
		map1.put("user", map.get("username").toString());
		map1.put("pass", map.get("password").toString());
		map1.put("tableName", map.get("tablename").toString());
		map1.put("countMap", "1");
		map1.put("importPath", map.get("targetdir").toString());
		map1.put("hdfsUri", map.get("hdfsUrl").toString());
		map1.put("split", ",");
		map1.put("hadoophome", Configs.get("SqoopConfigs.hadoophome"));
		map1.put("sqoophome", Configs.get("SqoopConfigs.sqoophome"));
		int result = 1;
		try{
			result = SqoopUtil.RDBMSToHdfs(map1);
		}catch(Exception e){
			e.printStackTrace();
		}
		
		if(result==0){
			resultMap.put("retcode", "200");
			resultMap.put("retmsg", "成功");
		}else{
			resultMap.put("retcode", "500");
			resultMap.put("retmsg", "失败");
		}
		
		return resultMap;
	}
}
