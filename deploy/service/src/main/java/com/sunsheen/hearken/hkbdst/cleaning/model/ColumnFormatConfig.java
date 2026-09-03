package com.sunsheen.hearken.hkbdst.cleaning.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 全局「格式标准化」配置，对应 DataX job JSON 顶层的 {@code common.column.*}，
 * 在本平台中对应清洗规则 JSON 根级的 {@code global} 块。
 *
 * <pre>{@code
 * "global": {
 *   "datetime_format": "yyyy-MM-dd HH:mm:ss",
 *   "date_format":     "yyyy-MM-dd",
 *   "time_format":     "HH:mm:ss",
 *   "extra_formats":   ["yyyy/MM/dd", "yyyyMMdd"],
 *   "time_zone":       "GMT+8",
 *   "encoding":        "UTF-8"
 * }
 * }</pre>
 */
public class ColumnFormatConfig {

    private String datetimeFormat = "yyyy-MM-dd HH:mm:ss";
    private String dateFormat = "yyyy-MM-dd";
    private String timeFormat = "HH:mm:ss";
    private List<String> extraFormats = Collections.emptyList();
    private String timeZone = "GMT+8";
    private String encoding = "UTF-8";

    public static ColumnFormatConfig defaults() {
        return new ColumnFormatConfig();
    }

    public String getDatetimeFormat() {
        return datetimeFormat;
    }

    public ColumnFormatConfig setDatetimeFormat(String datetimeFormat) {
        this.datetimeFormat = datetimeFormat;
        return this;
    }

    public String getDateFormat() {
        return dateFormat;
    }

    public ColumnFormatConfig setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
        return this;
    }

    public String getTimeFormat() {
        return timeFormat;
    }

    public ColumnFormatConfig setTimeFormat(String timeFormat) {
        this.timeFormat = timeFormat;
        return this;
    }

    public List<String> getExtraFormats() {
        return extraFormats;
    }

    public ColumnFormatConfig setExtraFormats(List<String> extraFormats) {
        this.extraFormats = null == extraFormats
                ? Collections.<String>emptyList() : new ArrayList<String>(extraFormats);
        return this;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public ColumnFormatConfig setTimeZone(String timeZone) {
        this.timeZone = timeZone;
        return this;
    }

    public String getEncoding() {
        return encoding;
    }

    public ColumnFormatConfig setEncoding(String encoding) {
        this.encoding = encoding;
        return this;
    }
}
