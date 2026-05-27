package com.sunsheen.hkbp.rs.inner.common.cataloginternet;

import java.util.HashMap;
import java.util.Map;
import org.hibernate.Query;
import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.rs.cataloginternet.Mysqlremovekey")
public class Mysqlremovekey {
	// 验证字段名首字母不能为下划线或者数字，长度不能大于30个字符,首字母前三位不能为sys,且不能有数据库关键字
	@WebRemote
	public Map<String, Object> checkkey(HashMap<String, Object> arraydat) {
		DBSession postSession = DataBaseUtil.getStatelessHibernateSession();// post数据库连接（业务数据库）
		Map<String, Object> ret = new HashMap<String, Object>();
		Map<String, Object> main = new HashMap<String, Object>();
		main = arraydat;
		postSession.beginTransaction();
		((String) main.get("comdataitemid")).trim();
		String mm = ((String) main.get("comdataitemid")).toLowerCase();
		String orc = "";
		if (mm.length() >= 3) {
			orc = mm.substring(0, 3);
		}
		char m = mm.charAt(0);
		if (orc.equals("sys")) {
			System.out.println("oracl的关键字中不能用sys开头");
			ret.put("ret", "2");
			ret.put("mag", "头字母不能用_");
		} else if ('0' <= m && m <= '9') {
			System.out.println("进入到数据cccccc");
			ret.put("ret", "2");
			ret.put("mag", "头字母不能用数字");
		} else if (m == '_') {
			System.out.println("进入到数据bbbbbb");
			ret.put("ret", "2");
			ret.put("mag", "头字母不能用_");
		} else if (mm.length() > 30) {
			ret.put("ret", "2");
			ret.put("mag", "字段名长度不能大于30");
		}
		Query typeQuery = postSession
				.createSQLQuery("select count(*) as act from  com_database_key where key_code=?");
		typeQuery.setString(0, mm);
		typeQuery.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		Map<String, Object> ac = (Map<String, Object>) typeQuery.uniqueResult();
		String acc = ac.get("act").toString();
		if (acc.equals("1")) {
			ret.put("retcode", "0");
			ret.put("mag", "存在关键字");
		} else {
			ret.put("retcode", "1");
			ret.put("mag", "操作成功");
		}
		postSession.close();
		return ret;
	}
}
