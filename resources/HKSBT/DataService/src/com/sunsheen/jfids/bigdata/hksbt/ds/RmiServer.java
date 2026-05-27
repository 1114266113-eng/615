package com.sunsheen.jfids.bigdata.hksbt.ds;

import java.net.MalformedURLException;
import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;

import javax.servlet.http.HttpServlet;
import com.sunsheen.jfids.system.config.Configs;

/**
 * 我也不知道写点什么，但是不写又感觉不好
 * 注册rmi服务
 * 
 */
public class RmiServer extends HttpServlet{

	private static final long serialVersionUID = 1346721647804558886L;
	public void init(){
		String url=Configs.get("DataService.rmiUrl");
		try {
			LocateRegistry.createRegistry(Integer.parseInt(Configs.get("DataService.port")));
			Naming.rebind(url,new DataServerImp());
			System.out.println("The dataservice was created successfully！");
		} catch (NumberFormatException e) {
			e.printStackTrace();
		} catch (RemoteException e) {
			e.printStackTrace();
		} catch (MalformedURLException e) {
			e.printStackTrace();
		}
	}
}
