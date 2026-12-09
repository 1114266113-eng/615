package com.sunsheen.hearken.hkbdst.filein;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;

import io.minio.GetPresignedObjectUrlArgs;
import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.Result;
import io.minio.http.Method;
import io.minio.messages.Bucket;
import io.minio.messages.Item;

/**
 * MinIO 对象存储接口：非结构化数据采集配置中浏览桶内文件、选择要导入的文件，
 * 以及查看已导入文件时生成临时访问地址。
 */
@RestController
@RequestMapping("/data")
public class MinioController {

    private static final Logger log = LoggerFactory.getLogger(MinioController.class);

    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";

    @Autowired
    private DynamicDataSourceConfig dataSources;

    /** 浏览 MinIO 桶内的目录与文件（prefix 为空时浏览根目录） */
    @PostMapping("/MinioObjectList")
    public Map<String, Object> objectList(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String endpoint = normalizeEndpoint(str(body, "endpoint"));
            String accessKey = str(body, "access_key");
            String secretKey = str(body, "secret_key");
            String bucket = str(body, "bucket");
            String prefix = str(body, "prefix");
            if (endpoint == null || endpoint.isEmpty()) {
                throw new RuntimeException("MinIO 服务地址不能为空");
            }
            if (accessKey == null || accessKey.isEmpty() || secretKey == null || secretKey.isEmpty()) {
                throw new RuntimeException("MinIO 用户名和密码不能为空");
            }
            MinioClient client = MinioClient.builder()
                    .endpoint(endpoint)
                    .credentials(accessKey, secretKey)
                    .build();
            client.setTimeout(15000, 15000, 15000);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("prefix", prefix == null ? "" : prefix);

            // 未填写桶名称时返回桶列表，便于选择
            if (bucket == null || bucket.isEmpty()) {
                List<Map<String, Object>> buckets = new ArrayList<>();
                for (Bucket b : client.listBuckets()) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", b.name());
                    item.put("creation_date", b.creationDate() == null ? "" : b.creationDate().toString());
                    buckets.add(item);
                }
                result.put("buckets", buckets);
                result.put("folders", new ArrayList<>());
                result.put("files", new ArrayList<>());
                return ok(result);
            }

            List<Map<String, Object>> folders = new ArrayList<>();
            List<Map<String, Object>> files = new ArrayList<>();
            Iterable<Result<Item>> objects = client.listObjects(ListObjectsArgs.builder()
                    .bucket(bucket)
                    .prefix(prefix == null ? "" : prefix)
                    .delimiter("/")
                    .recursive(false)
                    .build());
            for (Result<Item> obj : objects) {
                Item item = obj.get();
                String objectName = item.objectName();
                if (item.isDir()) {
                    Map<String, Object> folder = new LinkedHashMap<>();
                    folder.put("name", objectName);
                    folder.put("prefix", objectName);
                    folders.add(folder);
                } else {
                    Map<String, Object> file = new LinkedHashMap<>();
                    file.put("object_name", objectName);
                    file.put("name", objectName.substring(objectName.lastIndexOf('/') + 1));
                    long size = item.size();
                    file.put("size", size);
                    file.put("size_text", humanSize(size));
                    file.put("last_modified", item.lastModified() == null ? "" : item.lastModified().toString());
                    files.add(file);
                }
            }
            result.put("buckets", new ArrayList<>());
            result.put("folders", folders);
            result.put("files", files);
            return ok(result);
        } catch (Exception e) {
            log.error("MinIO 文件浏览失败", e);
            return fail("MinIO 文件浏览失败：" + e.getMessage());
        }
    }

    /** 根据采集配置生成文件临时访问地址（预签名 URL，7 天有效） */
    @PostMapping("/MinioPresignedUrl")
    public Map<String, Object> presignedUrl(@RequestBody(required = false) Map<String, Object> body) {
        try {
            String configId = str(body, "in_file_config_id");
            String objectName = str(body, "file_path");
            if (configId == null || configId.isEmpty()) {
                throw new RuntimeException("采集配置ID不能为空");
            }
            if (objectName == null || objectName.isEmpty()) {
                throw new RuntimeException("文件路径不能为空");
            }
            JdbcTemplate jt = new JdbcTemplate(bizDataSource());
            List<Map<String, Object>> rows = jt.queryForList(
                    "SELECT INWAY, SERVER_IP, USERNAME, PASSWD, BUCKET_NAME FROM BDST_IN_FILE_CONFIG WHERE IN_FILE_CONFIG_ID = ?",
                    configId);
            if (rows.isEmpty()) {
                throw new RuntimeException("采集配置不存在：" + configId);
            }
            Map<String, Object> cfg = new LinkedHashMap<>();
            rows.get(0).forEach((k, v) -> cfg.put(String.valueOf(k).toLowerCase(), v));
            String endpoint = normalizeEndpoint(str(cfg, "server_ip"));
            String bucket = str(cfg, "bucket_name");
            MinioClient client = MinioClient.builder()
                    .endpoint(endpoint)
                    .credentials(str(cfg, "username"), str(cfg, "passwd"))
                    .build();
            client.setTimeout(15000, 15000, 15000);
            String url = client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(bucket)
                    .object(objectName)
                    .expiry(7, TimeUnit.DAYS)
                    .build());
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("url", url);
            return ok(result);
        } catch (Exception e) {
            log.error("MinIO 文件访问地址生成失败", e);
            return fail("MinIO 文件访问地址生成失败：" + e.getMessage());
        }
    }

    private DataSource bizDataSource() {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = all.get(BIZ_PERSISTENCE_UNIT);
        if (ds == null) {
            ds = all.get(DEFAULT_PERSISTENCE_UNIT);
        }
        if (ds == null) {
            throw new RuntimeException("未获取到业务主库数据源");
        }
        return ds;
    }

    private String normalizeEndpoint(String endpoint) {
        if (endpoint == null) {
            return "";
        }
        String value = endpoint.trim();
        if (!value.isEmpty() && !value.startsWith("http://") && !value.startsWith("https://")) {
            value = "http://" + value;
        }
        return value;
    }

    private String str(Map<String, Object> body, String key) {
        if (body == null) {
            return "";
        }
        Object value = body.get(key);
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String humanSize(long size) {
        if (size >= 1073741824L) {
            return String.format("%.2f GB", size / 1073741824.0);
        }
        if (size >= 1048576L) {
            return String.format("%.2f MB", size / 1048576.0);
        }
        if (size >= 1024L) {
            return String.format("%.2f KB", size / 1024.0);
        }
        return size + " B";
    }

    private Map<String, Object> ok(Object data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("msg", "ok");
        result.put("data", data);
        return result;
    }

    private Map<String, Object> fail(String msg) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 500);
        result.put("msg", msg == null || msg.isBlank() ? "操作失败" : msg);
        result.put("data", null);
        return result;
    }
}
