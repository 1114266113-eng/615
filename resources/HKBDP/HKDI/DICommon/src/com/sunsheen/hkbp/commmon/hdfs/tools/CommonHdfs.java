package com.sunsheen.hkbp.commmon.hdfs.tools;

import java.io.Closeable;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FSDataInputStream;
import org.apache.hadoop.fs.FSDataOutputStream;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.FileUtil;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.IOUtils;

public class CommonHdfs implements Closeable {

	private static FileSystem fs;

	private CommonHdfs() {
	};

	static {
		init();
	}

	private static void init() {
		Configuration cfg = new Configuration();
		try {
			fs = FileSystem.get(URI.create(ContantsHdfs.root), cfg);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	
	public static boolean delFile(String path){
		Path p = new Path(path);
		try {
			return fs.delete(p, true);
		} catch (IOException e) {
			e.printStackTrace();
			return false;
		}
	}

	/**
	 * 获取文件名
	 * @param path
	 * @return
	 */
	public static String getName(String path){
		Path p = new Path(path);
		return p.getName();
	}
	/**
	 * 判断是否为目录
	 * 
	 * @param path
	 * @return
	 */
	public static boolean isDir(String path) {
		try {
			return fs.isDirectory(new Path(path));
		} catch (IOException e) {
			return false;
		}
	}

	/**
	 * 创建目录
	 * 
	 * @param path
	 * @return
	 */
	public static boolean mkdir(String path) {
		try {
			return fs.mkdirs(new Path(path));
		} catch (IOException e) {
			return false;
		}
	}
	
	/**
	 * 重命名文件夹
	 * 
	 * @param path
	 * @return
	 */
	public static boolean renamedir(String path,String newPath) {
		try {
			return fs.rename(new Path(path), new Path(newPath));
		} catch (IOException e) {
			return false;
		}
	}

	/**
	 * 文件上传
	 * 
	 * @param upPath
	 *            上传路径
	 * @param localFile
	 *            上传文件
	 */
	public static boolean uploadFile(String upPath, String localFile) {
		FSDataOutputStream fsdos = null;
		InputStream is = null;
		try {
			fsdos = fs.create(new Path(upPath));
			is = new FileInputStream(localFile);
			// IOUtils.copyBytes(is,fsdos,1024*4);
			byte[] buf = new byte[1024 * 2];
			int bytesRead = 0;
			while ((bytesRead = is.read(buf, 0, buf.length)) != -1) {
				fsdos.write(buf, 0, bytesRead);
			}
			fsdos.flush();
		} catch (IOException e) {
			throw new HdfsException("hdfs 文件上传异常", e);
		} finally {
			closeIgnoringIOException(is);
			closeIgnoringIOException(fsdos);
		}
		return true;
	}

	/**
	 * 文件下载
	 * 
	 * @param destPath
	 * @param localFile
	 * @return
	 */
	public static boolean downloadFile(String destPath, String localFile) {
		FSDataInputStream fsdis = null;
		OutputStream os = null;
		if (!exist(destPath)) {
			return false;
		}
		try {
			fsdis = fs.open(new Path(destPath));
			os = new FileOutputStream(localFile);
			IOUtils.copyBytes(fsdis, os, 1024 * 2);
		} catch (IOException e) {
			throw new HdfsException("hdfs 文件下载异常", e);
		} finally {
			closeIgnoringIOException(os);
			closeIgnoringIOException(fsdis);
		}
		return true;
	}

	public static boolean exist(String path) {
		try {
			return fs.exists(new Path(path));
		} catch (IOException e) {
			return false;
		}
	}

	/**
	 * 获取文件
	 * 
	 * @param path
	 *            字符数组，目标文件路径，可以指定多个
	 * @param regex
	 *            正则表达式，可以为 null，匹配不满足 regex 中的文件
	 * @return 文件列表
	 */
	public static String[] listFiles(String[] path, String regex) {
		FileStatus[] fileStatuses;
		Path[] paths = new Path[path.length];
		for (int i = 0, j = path.length; i < j; i++) {
			paths[i] = new Path(path[i]);
		}
		try {
			if (regex == null) {
				fileStatuses = fs.listStatus(paths);
			} else {
				fileStatuses = fs.listStatus(paths, new RegexExcludePathFilter(
						regex));
			}
		} catch (IOException e) {
			throw new HdfsException("hdfs 列出文件列表异常", e);
		}
		if (fileStatuses == null) {
			return null;
		}
		Path[] destPath = FileUtil.stat2Paths(fileStatuses);
		String[] result = new String[destPath.length];
		for (int i = 0, j = result.length; i < j; i++) {
			result[i] = destPath[i].toString();
		}
		return result;
	}

	/**
	 * 获取文件
	 * 
	 * @param pathRegex
	 *            正则表达式，匹配满足 pathRegex 的文件
	 * @param notMatch
	 *            正则表达式，可以为null，匹配不满足 regex 中的文件
	 * @return 文件列表
	 */
	public static String[] machFiles(String pathRegex, String notMatch) {
		FileStatus[] fileStatuses;
		try {
			if (notMatch == null) {
				fileStatuses = fs.globStatus(new Path(pathRegex));
			} else {
				fileStatuses = fs.globStatus(new Path(pathRegex),
						new RegexExcludePathFilter(notMatch));
			}
		} catch (IOException e) {
			throw new HdfsException("hdfs 正则匹配文件列表异常", e);
		}
		if (fileStatuses == null) {
			return null;
		}
		Path[] destPath = FileUtil.stat2Paths(fileStatuses);
		String[] result = new String[destPath.length];
		for (int i = 0, j = result.length; i < j; i++) {
			result[i] = destPath[i].toString();
		}
		return result;
	}

	@Override
	public void close() throws IOException {

	}

	private static void closeIgnoringIOException(Closeable c) {
		if (c != null) {
			try {
				c.close();
			} catch (IOException ex) {
				throw new HdfsException("hdfs 异常", ex);
			}
		}
	}
}
