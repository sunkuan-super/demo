package com.sk.sparksql.datasource

import java.sql.{Connection, DriverManager}
import java.util.Properties

/** Apache Kyuubi connects to HiveServer2 without embedding a local Hive metastore. */
object HiveJDBC {
  val driver = "org.apache.kyuubi.jdbc.KyuubiHiveDriver"

  def checkDriver(url: String): Unit = {
    require(url.startsWith("jdbc:kyuubi://"), "HIVE_JDBC_URL must use jdbc:kyuubi://")
    Class.forName(driver)
    require(DriverManager.getDriver(url).getClass.getName == driver, "Unexpected HiveServer2 driver")
  }

  def withConnection[A](body: Connection => A): A = {
    val url = sys.env.getOrElse("HIVE_JDBC_URL",
      throw new IllegalStateException("HIVE_JDBC_URL is required"))
    checkDriver(url)
    val props = new Properties()
    sys.env.get("HIVE_JDBC_USER").foreach(u => props.setProperty("user", u))
    sys.env.get("HIVE_JDBC_PASSWORD").foreach(p => props.setProperty("password", p))
    val conn = DriverManager.getConnection(url, props)
    try body(conn) finally conn.close()
  }

  def main(args: Array[String]): Unit = withConnection { conn =>
    println(s"Connected via ${conn.getMetaData.getDriverName}")
  }
}
