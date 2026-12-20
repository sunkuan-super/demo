package com.sk.sparksql.datasource

import java.sql.Statement

/** SQL runs on HiveServer2. Stream the rows instead of collecting them on the driver. */
object ReadFromHive {
  private def show(statement: Statement, sql: String): Unit = {
    val rows = statement.executeQuery(sql)
    try {
      val columns = 1 to rows.getMetaData.getColumnCount
      while (rows.next()) println(columns.map(i => rows.getString(i)).mkString("\t"))
    } finally rows.close()
  }

  def main(args: Array[String]): Unit = HiveJDBC.withConnection { conn =>
    val statement = conn.createStatement()
    try {
      show(statement, "show databases")
      statement.execute("use sk")
      show(statement, "show tables")
      show(statement, "select count(1) from up_sms_detail")
      show(statement, "select * from submit_sms_detail limit 100000")
    } finally statement.close()
  }
}
