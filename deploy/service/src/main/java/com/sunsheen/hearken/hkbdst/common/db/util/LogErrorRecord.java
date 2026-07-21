package com.sunsheen.hearken.hkbdst.common.db.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;

public class LogErrorRecord {
    private static final String ERROR_FILEPATH = "/app/data/hkbdst2026/gather/error_";
    public static void recordError(Object chunk, String in_db_config_id) {
        // TODO Auto-generated method stub
        try {
            String dateString = in_db_config_id + "_" + new SimpleDateFormat("yyyyMMddHH").format(new Date());
            String filepath = ERROR_FILEPATH+dateString+".txt";
            if(!Files.exists(Paths.get(filepath))){
                Files.createFile(Paths.get(filepath));
            }
            Path path = Paths.get(filepath);
            //写入当前时间
            String currentTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            Files.write(path, currentTime.getBytes(StandardCharsets.UTF_8));
            Files.write(path, "\n".getBytes(StandardCharsets.UTF_8));
            Files.write(path, chunk.toString().getBytes(StandardCharsets.UTF_8));
            Files.write(path, "\n".getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }
}
