package com.sk.hbase;

import static org.junit.jupiter.api.Assertions.*;
import org.apache.hadoop.hbase.HBaseConfiguration;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.Put;
import org.apache.hadoop.hbase.client.Scan;
import org.apache.hadoop.hbase.util.Bytes;
import org.junit.jupiter.api.Test;

class HBaseClasspathTest {
    @Test void initializesClientWithoutEmbeddedLang2() throws Exception {
        assertNotNull(HBaseConfiguration.create());
        assertEquals("kafka_offsets", TableName.valueOf("kafka_offsets").getNameAsString());
        byte[] key = Bytes.toBytes("events:group:1000");
        Put put = new Put(key).addColumn(Bytes.toBytes("offsets"), Bytes.toBytes("0"), Bytes.toBytes("8"));
        assertArrayEquals(put.getRow(), new Scan().withStartRow(key).setReversed(true).getStartRow());
        Class.forName("org.apache.hadoop.hbase.client.ConnectionFactory");
        for (String name : new String[]{"org.apache.commons.lang.ClassUtils",
                "org.apache.hadoop.hbase.shaded.org.apache.commons.lang.ClassUtils"}) {
            assertThrows(ClassNotFoundException.class, () -> Class.forName(name), name);
        }
    }
}
