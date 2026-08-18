package com.sunsheen.hearken.hkbdst.filein.componnet.utils;

import org.csource.fastdfs.StorageClient;
import org.csource.fastdfs.StorageClient1;
import org.csource.fastdfs.StorageServer;
import org.csource.fastdfs.TrackerClient;
import org.csource.fastdfs.TrackerGroup;
import org.csource.fastdfs.TrackerServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.sunsheen.hearken.hkbdst.filein.componnet.BdstInFileConfig;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileInfo;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class FastdfsUtil {

    private static final Logger log = LoggerFactory.getLogger(FastdfsUtil.class);

    /** 每个 IP 最大保留的空闲连接数 */
    private static final int MAX_IDLE_SIZE = 8;
    /** 每个 IP 最大总连接数（含借出） */
    private static final int MAX_TOTAL_SIZE = 16;

    /** 连接池：按 serverIp 隔离 */
    private final ConcurrentHashMap<String, LinkedBlockingQueue<TrackerServer>> idlePools = new ConcurrentHashMap<>();
    /** 当前总连接数（用于控制上限） */
    private final ConcurrentHashMap<String, AtomicInteger> totalCounts = new ConcurrentHashMap<>();

    /**
     * 使用 cfg 配置上传文件到 FastDFS。
     * 该方法会把输入流写入系统临时文件，再调用本地文件上传，避免一次性将文件读入内存。
     * 临时文件在上传完成后立即删除。
     */
    public String uploadFile(InputStream is, String extension, BdstInFileConfig cfg, FileInfo fileInfo) throws Exception {
        validateCfg(cfg);
        if (is == null) {
            throw new IllegalArgumentException("输入流不能为空");
        }

        long totalBytes = fileInfo == null ? 0L : parseFileSize(fileInfo.getSize());
        InputStream trackedStream = fileInfo == null ? is : new ProgressInputStream(is, fileInfo, totalBytes);

        File tempFile = null;
        try {
            tempFile = createTempFileFromStream(trackedStream, fileInfo);
            if (fileInfo != null) {
                fileInfo.setProgress(100D);
                fileInfo.setStatusName("文件采集完成，正在上传");
            }
            return uploadFile(tempFile, extension, cfg);
        } finally {
            if (tempFile != null && tempFile.exists()) {
                try {
                    Files.delete(tempFile.toPath());
                } catch (IOException e) {
                    log.warn("[FastDFS] 删除临时文件失败: {}", tempFile.getAbsolutePath(), e);
                }
            }
        }
    }

    private File createTempFileFromStream(InputStream is, FileInfo fileInfo) throws IOException {
        File tempFile = Files.createTempFile("fastdfs_upload_", ".tmp").toFile();
        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(tempFile)) {
            byte[] buffer = new byte[8192];
            int read;
            long totalBytes = 0L;
            while ((read = is.read(buffer)) != -1) {
                fos.write(buffer, 0, read);
                totalBytes += read; 
            }
            fos.flush();
            if (fileInfo != null) {
                fileInfo.setSize(String.valueOf(totalBytes));
            }
        } catch (IOException e) {
            tempFile.delete();
            throw e;
        }
        return tempFile;
    }

    private static class ProgressInputStream extends InputStream {
        private final InputStream in;
        private final FileInfo fileInfo;
        private final long totalBytes;
        private final long startTime;
        private long readBytes;

        public ProgressInputStream(InputStream in, FileInfo fileInfo, long totalBytes) {
            this.in = in;
            this.fileInfo = fileInfo;
            this.totalBytes = totalBytes;
            this.startTime = System.currentTimeMillis();
            this.readBytes = 0L;
        }

        @Override
        public int read() throws IOException {
            int b = in.read();
            if (b != -1) {
                readBytes++;
                updateUploadProgress(fileInfo, readBytes, totalBytes, startTime);
            }
            return b;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            int count = in.read(b, off, len);
            if (count != -1) {
                readBytes += count;
                updateUploadProgress(fileInfo, readBytes, totalBytes, startTime);
            }
            return count;
        }

        @Override
        public void close() throws IOException {
            in.close();
        }
    }

    private static void updateUploadProgress(FileInfo fileInfo, long readBytes, long totalBytes, long startTime) {
        if (fileInfo == null) {
            return;
        }
        if (totalBytes > 0L) {
            double progress = Math.min(100D, readBytes * 100D / totalBytes);
            fileInfo.setProgress(roundTwo(progress));
        } else {
            fileInfo.setProgress(0D);
        }

        long elapsedMillis = Math.max(1L, System.currentTimeMillis() - startTime);
        double speedKbPerSecond = readBytes * 1000D / (elapsedMillis * 1024D);
        fileInfo.setSpeed(roundTwo(speedKbPerSecond));
    }

    private long parseFileSize(String size) {
        if (size == null || size.trim().isEmpty()) {
            return 0L;
        }
        String value = size.trim().toUpperCase();
        try {
            if (value.endsWith("TB")) {
                return (long) (Double.parseDouble(value.substring(0, value.length() - 2).trim()) * 1024D * 1024D * 1024D * 1024D);
            }
            if (value.endsWith("GB")) {
                return (long) (Double.parseDouble(value.substring(0, value.length() - 2).trim()) * 1024D * 1024D * 1024D);
            }
            if (value.endsWith("MB")) {
                return (long) (Double.parseDouble(value.substring(0, value.length() - 2).trim()) * 1024D * 1024D);
            }
            if (value.endsWith("KB")) {
                return (long) (Double.parseDouble(value.substring(0, value.length() - 2).trim()) * 1024D);
            }
            if (value.endsWith("B")) {
                return Long.parseLong(value.substring(0, value.length() - 1).trim());
            }
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private static double roundTwo(double value) {
        return Math.round(value * 100D) / 100D;
    }

    public String uploadFile(File localFile, String extension, BdstInFileConfig cfg) throws Exception {
        validateCfg(cfg);

        TrackerServer trackerServer = borrowTrackerServer(cfg);
        try {
            String storageHost = trackerServer.getInetSocketAddress().getHostString();
            int storagePort = 23000;
            StorageServer storageServer = new StorageServer(storageHost, storagePort, 0);
            StorageClient1 client = new StorageClient1(trackerServer, storageServer);
            String fileId = client.upload_file1(localFile.getAbsolutePath(), extension, null);
            if (fileId == null) {
                throw new IOException("上传失败，storage 返回空 fileId");
            }
            log.info("[FastDFS] 上传成功 fileId={}, server={}:{}", fileId, cfg.getStorage_server_ip(), storagePort);
            return fileId;
        } finally {
            returnTrackerServer(cfg, trackerServer);
        }
    }

    

    /**
     * 根据 cfg 配置获取完整的访问 URL
     */
    public String getFullUrl(String fileId, BdstInFileConfig cfg) {
        validateCfg(cfg);
        String url = resolveWebServerUrl(cfg);
        if (!url.endsWith("/")) {
            url = url + "/";
        }
        return url + fileId;
    }

    /**
     * 删除 FastDFS 中的文件
     * @param fileId 文件标识，格式如 group1/M00/00/00/xxx.png
     * @param cfg FastDFS 配置
     * @return 删除是否成功
     */
    public boolean deleteFile(String fileId, BdstInFileConfig cfg) throws Exception {
        validateCfg(cfg);
        if (fileId == null || fileId.isEmpty()) {
            throw new IllegalArgumentException("fileId 不能为空");
        }

        log.info("[FastDFS] 删除文件 fileId={}, server={}", fileId, cfg.getStorage_server_ip());

        TrackerServer trackerServer = borrowTrackerServer(cfg);
        try {
            String storageHost = trackerServer.getInetSocketAddress().getHostString();
            int storagePort = 23000;
            StorageServer storageServer = new StorageServer(storageHost, storagePort, 0);
            StorageClient client = new StorageClient(trackerServer, storageServer);
            //fileid格式为/group1/M00/00/02/rBLCBmpFvDKAUQDWAdsfMIP-TQQ677.pdf
            String groupName = fileId.split("/")[1];
            String remoteFilePath = fileId.replace("/"+groupName+"/","");
            int result = client.delete_file(groupName, remoteFilePath);
            if (result == 0) {
                log.info("[FastDFS] 删除成功 fileId={}", fileId);
                return true;
            } else {
                log.warn("[FastDFS] 删除失败 fileId={}, error code={}", fileId, result);
                return false;
            }
        } finally {
            returnTrackerServer(cfg, trackerServer);
        }
    }

    // ==================== 连接池管理 ====================

    /**
     * 从连接池借出 TrackerServer
     */
    private TrackerServer borrowTrackerServer(BdstInFileConfig cfg) throws IOException {
        String key = cfg.getStorage_server_ip();
        LinkedBlockingQueue<TrackerServer> pool = idlePools.computeIfAbsent(key, k -> new LinkedBlockingQueue<>());

        // 尝试从空闲池获取有效连接
        TrackerServer server;
        while ((server = pool.poll()) != null) {
            if (isValid(server)) {
                log.debug("[FastDFS] 从连接池复用 TrackerServer: {}", key);
                return server;
            }
            // 失效连接，销毁
            closeQuietly(server);
            totalCounts.computeIfAbsent(key, k -> new AtomicInteger(0)).decrementAndGet();
        }

        // 池中没有可用连接，检查是否达到总上限
        AtomicInteger total = totalCounts.computeIfAbsent(key, k -> new AtomicInteger(0));
        if (total.get() >= MAX_TOTAL_SIZE) {
            // 达到上限，等待其他连接归还（最多等 5 秒）
            try {
                server = pool.poll(5, java.util.concurrent.TimeUnit.SECONDS);
                if (server != null && isValid(server)) {
                    return server;
                }
                if (server != null) {
                    closeQuietly(server);
                    total.decrementAndGet();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // 新建连接
        total.incrementAndGet();
        try {
            TrackerServer newServer = newTrackerConnection(cfg);
            log.debug("[FastDFS] 新建 TrackerServer: {}", key);
            return newServer;
        } catch (IOException e) {
            total.decrementAndGet();
            throw e;
        }
    }

    /**
     * 将 TrackerServer 归还到连接池
     */
    private void returnTrackerServer(BdstInFileConfig cfg, TrackerServer server) {
        if (server == null) return;

        String key = cfg.getStorage_server_ip();
        LinkedBlockingQueue<TrackerServer> pool = idlePools.get(key);

        if (!isValid(server)) {
            closeQuietly(server);
            totalCounts.computeIfAbsent(key, k -> new AtomicInteger(0)).decrementAndGet();
            log.debug("[FastDFS] 连接已失效，直接销毁: {}", key);
            return;
        }

        if (pool != null && pool.size() < MAX_IDLE_SIZE) {
            pool.offer(server);
            log.debug("[FastDFS] TrackerServer 归还连接池: {}", key);
        } else {
            closeQuietly(server);
            totalCounts.computeIfAbsent(key, k -> new AtomicInteger(0)).decrementAndGet();
            log.debug("[FastDFS] 连接池已满，直接关闭: {}", key);
        }
    }

    /**
     * 创建新的 TrackerServer 连接
     */
    private TrackerServer newTrackerConnection(BdstInFileConfig cfg) throws IOException {
        String trackerHost = cfg.getStorage_server_ip();
        int trackerPort = 22122;
        InetSocketAddress[] trackerServers = new InetSocketAddress[]{
            new InetSocketAddress(trackerHost, trackerPort)
        };
        TrackerGroup trackerGroup = new TrackerGroup(trackerServers);
        TrackerClient trackerClient = new TrackerClient(trackerGroup);
        return trackerClient.getConnection();
    }

    /**
     * 检查 TrackerServer 连接是否有效
     */
    private boolean isValid(TrackerServer server) {
        try {
            return server != null
                && server.getSocket() != null
                && !server.getSocket().isClosed()
                && server.getSocket().isConnected();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 静默关闭 TrackerServer
     */
    private void closeQuietly(TrackerServer trackerServer) {
        if (trackerServer != null) {
            try {
                trackerServer.close();
            } catch (IOException e) {
                log.warn("[FastDFS] 关闭 TrackerServer 失败", e);
            }
        }
    }

    // ==================== 配置解析 ====================

    private void validateCfg(BdstInFileConfig cfg) {
        if (cfg == null) {
            throw new IllegalArgumentException("BdstInFileConfig cfg 不能为空");
        }
        if (cfg.getStorage_server_ip() == null || cfg.getStorage_server_ip().isEmpty()) {
            throw new IllegalArgumentException("cfg.storage_server_ip 不能为空");
        }
    }

    private String resolveWebServerUrl(BdstInFileConfig cfg) {
        if (cfg.getStorage_server_ip() != null && !cfg.getStorage_server_ip().isEmpty()) {
            return "http://" + cfg.getStorage_server_ip() + ":8888";
        }
        throw new IllegalArgumentException("cfg.storage_server_ip 不能为空");
    }
}
