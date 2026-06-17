package com.sunsheen.hearken.hkbdst.filein.componnet.fastdfs;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.sunsheen.hearken.hkbdst.filein.componnet.utils.FastdfsUtil;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/fdfs")
public class FastdfsController {

    @Autowired
    private FastdfsUtil fastdfsUtil;

    private static final String TEST_FILE_PATH =
            "C:\\Users\\Lenovo\\Desktop\\test.md";

    @GetMapping("/test-upload")
    public Map<String, Object> testUpload() {
        Map<String, Object> result = new HashMap<>();
        try {
            String fileId = fastdfsUtil.uploadFile(TEST_FILE_PATH);
            String fullUrl = fastdfsUtil.getFullUrl(fileId);
            result.put("code", 200);
            result.put("message", "上传成功");
            result.put("fileId", fileId);
            result.put("url", fullUrl);
            result.put("sourceFile", TEST_FILE_PATH);
            System.out.println("[FastDFS 测试上传] fileId=" + fileId + ", url=" + fullUrl);
        } catch (IOException e) {
            result.put("code", 500);
            result.put("message", "上传失败: " + e.getMessage());
            e.printStackTrace();
        }
        return result;
    }

    @PostMapping("/upload")
    public Map<String, Object> upload(@RequestParam("file") MultipartFile file) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (file == null || file.isEmpty()) {
                result.put("code", 400);
                result.put("message", "上传文件不能为空");
                return result;
            }
            String fileId = fastdfsUtil.upload(file);
            String fullUrl = fastdfsUtil.getFullUrl(fileId);
            result.put("code", 200);
            result.put("message", "上传成功");
            result.put("fileId", fileId);
            result.put("url", fullUrl);
        } catch (IOException e) {
            result.put("code", 500);
            result.put("message", "上传失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/download")
    public ResponseEntity<byte[]> download(@RequestParam("fileId") String fileId,
                                           @RequestParam(value = "filename", required = false) String filename) {
        try {
            byte[] data = fastdfsUtil.download(fileId);
            if (data == null) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }
            String name = filename != null && !filename.isBlank() ? filename : fileId.replace("/", "_");
            String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", encoded);
            return new ResponseEntity<>(data, headers, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @DeleteMapping("/delete")
    public Map<String, Object> delete(@RequestParam("fileId") String fileId) {
        Map<String, Object> result = new HashMap<>();
        try {
            fastdfsUtil.delete(fileId);
            result.put("code", 200);
            result.put("message", "删除成功");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "删除失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/url")
    public Map<String, Object> getUrl(@RequestParam("fileId") String fileId) {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("fileId", fileId);
        result.put("url", fastdfsUtil.getFullUrl(fileId));
        return result;
    }
}
