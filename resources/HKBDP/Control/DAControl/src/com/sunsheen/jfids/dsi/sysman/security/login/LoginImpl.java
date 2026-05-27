package com.sunsheen.jfids.dsi.sysman.security.login;

import com.sunsheen.jfids.dsi.sysman.department.Ts_department;
import com.sunsheen.jfids.dsi.sysman.security.login.authgroup.Role;
import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.base.composite.data.query.QueryParameterImpl;
import com.sunsheen.jfids.system.persistence.ISession;
import com.sunsheen.jfids.system.security.login.ILogin;
import com.sunsheen.jfids.system.sysman.ISysUser;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.faces.application.FacesMessage;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import javax.servlet.ServletRequest;
import org.hibernate.Query;
import org.hibernate.transform.Transformers;
import org.jboss.seam.security.Credentials;
import org.jboss.seam.security.Identity;
import org.jboss.seam.web.IdentityRequestWrapper;
import org.osoa.sca.annotations.Reference;

public class LoginImpl implements ILogin {
	IDao dao;

	@Reference
	public void setDao(IDao dao) {
		this.dao = dao;
	}

	public ISysUser doLogin(Identity identity, Map data) {
		

		ISysUser currUser = new SysUser();
		if (FacesContext.getCurrentInstance() != null) {
			currUser.getInfo().put(
					"request",
					((IdentityRequestWrapper) FacesContext.getCurrentInstance()
							.getExternalContext().getRequest()).getRequest());
			currUser.getInfo().put(
					"ip",
					((IdentityRequestWrapper) FacesContext.getCurrentInstance()
							.getExternalContext().getRequest()).getRequest()
							.getRemoteAddr());
		}
		Query query = this.dao
				.getSession()
				.createSQLQuery(
						"select * from SV_USERDEPART where account=:account and password=:password");
		data.put("account", identity.getCredentials().getUsername());
		MD5 m = new MD5();
		data.put("password",
				m.getMD5ofStr(identity.getCredentials().getPassword()));
		QueryParameterImpl qp = new QueryParameterImpl();

		query = qp.initParameter(query, data);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		List userDataList = query.list();
		if (userDataList.size() > 0) {
			for (int i = 0; i < userDataList.size(); i++) {
				Map userData = (Map) userDataList.get(i);
				if (i == 0) {
					currUser.setAccount((String) data.get("username"));
					currUser.setId((String) userData.get("id"));
					currUser.setMemo((String) userData.get("memo"));
					currUser.setEmpid((String) userData.get("empid"));
					currUser.setUsername((String) userData.get("username"));
					currUser.setSexname((String) userData.get("sexname"));
					currUser.setAccount((String) userData.get("account"));
					currUser.getInfo().put("SKIN", userData.get("skin"));
					data.clear();
					data.put("id", currUser.getId());
					Query roleQuery = this.dao.getSession().createSQLQuery(
							"select * from SV_USERROLE where userid=:id");
					roleQuery = qp.initParameter(roleQuery, data);
					roleQuery
							.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
					List roleList = roleQuery.list();
					if (roleList != null) {
						for (int j = 0; j < roleList.size(); j++) {
							String roleid = (String) ((Map) roleList.get(j))
									.get("roleid");
							String text = (String) ((Map) roleList.get(j))
									.get("text");
							identity.addRole(roleid);
							currUser.getRole().add(new Role(roleid, text));
						}
					}
				}
				Ts_department depart = new Ts_department();
				depart.setId((String) userData.get("departid"));
				depart.setText((String) userData.get("departname"));
				currUser.getDepart().add(depart);
			}

			return currUser;
		}
		return null;
	}
}