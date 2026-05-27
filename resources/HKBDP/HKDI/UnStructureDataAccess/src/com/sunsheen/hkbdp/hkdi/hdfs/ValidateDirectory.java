package com.sunsheen.hkbdp.hkdi.hdfs;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.security.login.Session;

@Name("com.sunsheen.hkbdp.hkdi.hdfs.ValidateDirectory")
public class ValidateDirectory {
	
	private Configuration conf;
	private URI uri;

	@WebRemote
	public boolean validateDirectory(String filePath) {
		try {
			String userName = Session.getCurrUser().getAccount();
			System.setProperty("HADOOP_USER_NAME", userName);
			conf = new Configuration();
			String hdfsUri = Configs.get("Hadoop.HDFS_URI");
			if (hdfsUri.endsWith("/")) {
				hdfsUri.substring(0, hdfsUri.length() - 1);
			}
			uri = new URI(hdfsUri);
			FileSystem remote = FileSystem.get(uri, conf);
			return remote.isDirectory(new Path(uri.toString() + filePath));
		} catch (URISyntaxException e) {
			e.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		} finally {
			
		}
		return false;
	}
	
}
