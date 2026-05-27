package com.sunsheen.jfids.hkac.entities;

import org.codehaus.jackson.map.annotate.JsonSerialize;

import com.sunsheen.jfids.hkac.serializer.CustomDateSerializer;

/**
 * @Author: Veir
 * @Despriction:
 * @Date: Created at 2018/11/13 10:46
 * @Modify by:
 */
@JsonSerialize(include = JsonSerialize.Inclusion.NON_NULL)
public class FileInfo {
    private String path;
    private String name;
    @JsonSerialize(using = CustomDateSerializer.class)
    private long lastModify;

    @Override
    public String toString() {
        return "FileInfo{" +
                "path='" + path + '\'' +
                ", name='" + name + '\'' +
                ", lastModify=" + lastModify +
                '}';
    }

    public String getPath() {
        return path;
    }

    public FileInfo setPath(String path) {
        this.path = path;
        return this;
    }

    public String getName() {
        return name;
    }

    public FileInfo setName(String name) {
        this.name = name;
        return this;
    }

    public long getLastModify() {
        return lastModify;
    }

    public FileInfo setLastModify(long lastModify) {
        this.lastModify = lastModify;
        return this;
    }
}
