package com.sunsheen.hearken.hkbdst.filein.componnet.utils;

import jakarta.annotation.PostConstruct;
import org.csource.common.MyException;
import org.csource.fastdfs.ClientGlobal;
import org.csource.fastdfs.StorageClient1;
import org.csource.fastdfs.StorageServer;
import org.csource.fastdfs.TrackerClient;
import org.csource.fastdfs.TrackerServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

@Component
public class FastdfsUtil {

    private static final Logger log = LoggerFactory.getLogger(FastdfsUtil.class);

    @Value("${fdfs.tracker-server:192.168.5.57:22122}")
    private String trackerServer;

    @Value("${fdfs.connect-timeout-in-seconds:5}")
    private int connectTimeoutInSeconds;

    @Value("${fdfs.network-timeout-in-seconds:30}")
    private int networkTimeoutInSeconds;

    @Value("${fdfs.charset:UTF-8}")
    private String charset;

    @Value("${fdfs.web-server-url:http://192.168.5.57:8888}")
    private String webServerUrl;

    @PostConstruct
    public void init() {
        try {
            Properties props = new Properties();
            props.setProperty(ClientGlobal.PROP_KEY_TRACKER_SERVERS, trackerServer);
            props.setProperty(ClientGlobal.PROP_KEY_CONNECT_TIMEOUT_IN_SECONDS, String.valueOf(connectTimeoutInSeconds));
            props.setProperty(ClientGlobal.PROP_KEY_NETWORK_TIMEOUT_IN_SECONDS, String.valueOf(networkTimeoutInSeconds));
            props.setProperty(ClientGlobal.PROP_KEY_CHARSET, charset);
            ClientGlobal.initByProperties(props);
            // 防御性修复：如果 g_connect_timeout < 100，说明没做秒→毫秒转换
            if (ClientGlobal.getG_connect_timeout() < 100) {
                ClientGlobal.setG_connect_timeout(connectTimeoutInSeconds * 1000);
                ClientGlobal.setG_network_timeout(networkTimeoutInSeconds * 1000);
            }
            log.info("[FastDFS] 初始化完成, tracker={}, connect_timeout={}ms, network_timeout={}ms",
                     trackerServer, ClientGlobal.getG_connect_timeout(), ClientGlobal.getG_network_timeout());
        } catch (IOException | MyException e) {
            throw new RuntimeException("FastDFS 初始化失败: " + e.getMessage(), e);
        }
    }

    public String upload(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IOException("上传文件为空");
        }
        String originalFilename = file.getOriginalFilename();
        String extension = getExtension(originalFilename);
        try {
            StorageClient1 client = newStorageClient();
            String fileId = client.upload_file1(file.getBytes(), extension, null);
            if (fileId == null) {
                throw new IOException("上传失败，storage 返回空 fileId");
            }
            log.info("[FastDFS] 上传成功 fileId={}", fileId);
            return fileId;
        } catch (Exception e) {
            throw new IOException("上传异常: " + e.getMessage(), e);
        }
    }

    public String uploadFile(String filePath) throws IOException {
        File file = new File(filePath);
        if (!file.exists() || !file.isFile()) {
            throw new IOException("文件不存在: " + filePath);
        }
        String extension = getExtension(file.getName());
        try (InputStream is = new FileInputStream(file)) {
            byte[] bytes = is.readAllBytes();
            StorageClient1 client = newStorageClient();
            String fileId = client.upload_file1(bytes, extension, null);
            if (fileId == null) {
                throw new IOException("上传失败，storage 返回空 fileId");
            }
            log.info("[FastDFS] 本地上传成功 fileId={}, source={}", fileId, filePath);
            return fileId;
        } catch (Exception e) {
            throw new IOException("上传异常: " + e.getMessage(), e);
        }
    }

    public String uploadFile(InputStream is, String extension) throws Exception {
        
        byte[] bytes = is.readAllBytes();
        StorageClient1 client = newStorageClient();
        String fileId = client.upload_file1(bytes, extension, null);
        if (fileId == null) {
            throw new IOException("上传失败，storage 返回空 fileId");
        }
        return fileId;
    }

    public byte[] download(String fileId) throws IOException {
        try {
            StorageClient1 client = newStorageClient();
            byte[] data = client.download_file1(fileId);
            if (data == null) {
                throw new IOException("下载失败，storage 返回 null，fileId=" + fileId);
            }
            return data;
        } catch (Exception e) {
            throw new IOException("下载异常: " + e.getMessage(), e);
        }
    }

    public void delete(String fileId) throws IOException {
        try {
            StorageClient1 client = newStorageClient();
            int code = client.delete_file1(fileId);
            if (code != 0) {
                throw new IOException("删除失败，错误码: " + code);
            }
            log.info("[FastDFS] 删除成功 fileId={}", fileId);
        } catch (Exception e) {
            throw new IOException("删除异常: " + e.getMessage(), e);
        }
    }

    public String getFullUrl(String fileId) {
        String url = webServerUrl;
        if (!url.endsWith("/")) {
            url = url + "/";
        }
        return url + fileId;
    }

    private StorageClient1 newStorageClient() throws IOException, MyException {
        TrackerClient trackerClient = new TrackerClient();
        TrackerServer trackerServer = trackerClient.getConnection();
        // 注意：不调用 trackerClient.getStoreStorage() —— 它会用 Tracker 返回的
        // Docker 内部 IP（如 172.16.0.2）建立 socket 连接，外部无法访问
        String storageHost = trackerServer.getInetSocketAddress().getHostString();
        StorageServer storageServer = new StorageServer(storageHost, 23000, 0);
        return new StorageClient1(trackerServer, storageServer);
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1);
    }
}
