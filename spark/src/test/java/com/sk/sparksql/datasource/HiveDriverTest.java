package com.sk.sparksql.datasource;

import static org.junit.jupiter.api.Assertions.*;
import java.sql.DriverManager;
import org.junit.jupiter.api.Test;

class HiveDriverTest {
    @Test void loadsProductionDriverWithoutOpeningANetworkConnection() throws Exception {
        String url = "jdbc:kyuubi://localhost:10000/default";
        HiveJDBC.checkDriver(url);
        assertTrue(DriverManager.getDriver(url).acceptsURL(url));
        assertThrows(IllegalArgumentException.class, () -> HiveJDBC.checkDriver("jdbc:other://localhost"));
    }

    @Test void noEmbeddedLegacyHiveOrLang2() {
        for (String name : new String[]{"org.apache.commons.lang.ClassUtils",
                "org.apache.hive.org.apache.commons.lang.ClassUtils", "org.apache.hive.jdbc.HiveDriver",
                "org.apache.hadoop.hive.conf.HiveConf"}) {
            assertThrows(ClassNotFoundException.class, () -> Class.forName(name), name);
        }
    }
}
