package com.sunsheen.hkbdp.hkdi.hdfs;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FSDataInputStream;
import org.apache.hadoop.fs.FSDataOutputStream;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.FileUtil;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.IOUtils;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.security.login.Session;
/*
 * 文件合并
 */
@Name("com.sunsheen.hkbdp.hkdi.hdfs.FileMerge")
public class FileMerge {

	private Configuration conf;
	private URI uri;
	@WebRemote
	public String fileMerge(Map<String, String> map) {
		try {
			
			String fileType = map.get("fileType");
			String mergeName = map.get("fileName");
			String filePath = map.get("filePath");
			String userName = Session.getCurrUser().getAccount();
			System.setProperty("HADOOP_USER_NAME", userName);
			conf = new Configuration();
			String hdfsUri = Configs.get("Hadoop.HDFS_URI");
			if (hdfsUri.endsWith("/")) {
				hdfsUri.substring(0, hdfsUri.length() - 1);
			}
			uri = new URI(hdfsUri + filePath);
			FileSystem remote = FileSystem.get(uri, conf);
			FileStatus[] status = remote.listStatus(new Path(uri), new RegexAcceptPathFilter(String.format("^.*.%s$", fileType)));
			if (status.length == 0) return "该文件夹下无该类型文件，无法合并！";
			Path[] paths = FileUtil.stat2Paths(status);
			FSDataInputStream fis = null;
			FSDataOutputStream fos = null;
			SimpleDateFormat dateFormat = new SimpleDateFormat("-yyyy-MM-dd");
			String formatData = dateFormat.format(new Date());
			fos = remote.create(new Path(String.format(uri + "/%s.%s", mergeName
					+ formatData, fileType)));
			for (Path path : paths) {
				fis = remote.open(path);
				IOUtils.copyBytes(fis, fos, 4096, false);
				fis.close();
				remote.delete(path, false);
			}
			if (fos != null) {
				fos.close();
			}
		} catch (URISyntaxException e) {
			e.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		} finally {
			
		}
		return "合并成功";
	}
}
