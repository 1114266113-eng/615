package com.sunsheen.hkbdst.hkdts.sqltool;

import java.sql.Connection;
import java.util.HashMap;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.jfids.bigdata.greenplum.GPUtil;
import com.sunsheen.jfids.bigdata.greenplum.dao.GPDBUtil;
import com.sunsheen.jfids.system.config.Configs;

@Name("com.sunsheen.hkbdst.hkdts.sqltool.TableCopy")
public class TableCopy {

	@WebRemote
	public HashMap<String, Object> tableCopy(
			HashMap<String, Object> formData) {
		
		HashMap<String, Object> retMsg = new HashMap<String, Object>();
		retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
		retMsg.put("retmsg", "复制成功！");
		Connection con = null;
		try {
			con = GPDBUtil.getConnect(Configs.get("DataHandlerConfig.driver"), 
					Configs.get("DataHandlerConfig.url"), Configs.get("DataHandlerConfig.db_username"), Configs.get("DataHandlerConfig.db_password"));
			//首先检查表是否存在
			boolean isHas = (boolean)(GPUtil.isTableExit(con, formData.get("tableName").toString())).getContent();
			if(isHas){//若表已存在
				retMsg.put("retcode", ReturnMsg.FAIL_CODE);
				retMsg.put("retmsg", "复制失败！该表已存在！");
				return retMsg;
			}
			
		
		} catch (Exception e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}
		
		return retMsg;
	}
}
