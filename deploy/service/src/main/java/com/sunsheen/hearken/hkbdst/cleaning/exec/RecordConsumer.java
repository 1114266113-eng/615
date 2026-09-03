package com.sunsheen.hearken.hkbdst.cleaning.exec;

import com.sunsheen.hearken.hkbdst.cleaning.model.Record;

/**
 * 流式清洗的输出端回调。用于大数据量下避免把结果全量堆在内存里。 
 */
public interface RecordConsumer {

    void accept(Record record);
}
