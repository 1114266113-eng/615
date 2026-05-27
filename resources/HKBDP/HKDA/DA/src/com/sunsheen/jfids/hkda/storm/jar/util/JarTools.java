package com.sunsheen.jfids.hkda.storm.jar.util;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import clojure.main;

public class JarTools {
	public static void main(String[] args) throws FileNotFoundException {
		List<String> list = new ArrayList<>();
		list.add("C:/developer_tool/hearker/jboss-4.2.2-hearken_hkbp_base/server/default/deploy/HKBDST.war/WEB-INF/classes/com/sunsheen/jfids/hkda/storm/OracleSpout.class");
		list.add("C:/developer_tool/hearker/jboss-4.2.2-hearken_hkbp_base/server/default/deploy/HKBDST.war/WEB-INF/classes/com/sunsheen/jfids/hkda/storm/OracleBolt.class");
		new FileInputStream(new File(list.get(0)));
		try {
			//new JarTools().generateJar(list, "D://a.jar");
		} catch (Exception e) {
			e.printStackTrace();
		} 
	}
	public void generateJar(List<String> javaClassPaths,String targetPath) throws FileNotFoundException, IOException {

		System.out.println("*** --> 开始生成jar包...");
		String targetDirPath = targetPath.substring(0, targetPath.lastIndexOf("/"));
		File targetDir = new File(targetDirPath);
		if (!targetDir.exists()) {
			targetDir.mkdirs();
		}

		Manifest manifest = new Manifest();
		manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");

		JarOutputStream target = new JarOutputStream(new FileOutputStream(targetPath), manifest);
		writeClassFile(javaClassPaths, target);
		target.close();
		System.out.println("*** --> jar包生成完毕。");
	}
	
	private void writeClassFile(List<String> javaClassPaths, JarOutputStream target) throws IOException {
		BufferedInputStream in = null;
		try {

			for (String object : javaClassPaths) {
				object = object.replace("file:/", "")+".class";
				//String middleName = new File(object).getPath().replace("\\", "/").substring(this.getClass().getResource("/").toString().replace("file:/", "").length());
				String middleName = new File(object).getPath().replace("\\", "/").substring("C:\\developer_tool\\hearker\\jboss-4.2.2-hearken_hkbp_base\\server\\default\\deploy\\HKBDST.war\\WEB-INF\\classes\\".replace("\\", "/").length());
				JarEntry entry = new JarEntry(middleName);
				entry.setTime(new File(object).lastModified());
				target.putNextEntry(entry);
				in = new BufferedInputStream(new FileInputStream(new File(object)));

				byte[] buffer = new byte[1024];
				while (true) {
					int count = in.read(buffer);
					if (count == -1)
						break;
					target.write(buffer, 0, count);
				}
			}
			target.closeEntry();
		} finally {
			if (in != null)
				in.close();
		}
	}
}
