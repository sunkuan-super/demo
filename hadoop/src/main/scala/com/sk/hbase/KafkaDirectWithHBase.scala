package com.sk.hbase

import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.common.TopicPartition
import org.apache.kafka.common.serialization.StringDeserializer
import scala.collection.JavaConverters._
import org.apache.hadoop.hbase.{HBaseConfiguration, TableName}
import org.apache.hadoop.hbase.client.{ConnectionFactory, Put, Scan}
import org.apache.hadoop.hbase.util.Bytes
import org.apache.spark.SparkConf
import org.apache.spark.streaming.{Seconds, StreamingContext, Time}
import org.apache.spark.streaming.kafka010.{ConsumerStrategies, HasOffsetRanges, KafkaUtils, LocationStrategies, OffsetRange}


/**
 * @Title: KafkaDirectWithHBase
 * @Package: com.sk.hbase
 * @Description:
 * @Author: sunkuan
 * @Date: 2020/8/11 - 13:05
 */
object KafkaDirectWithHBase {
  // 保存Offset
  def saveOffsets(topicName: String, groupId: String,
                  offsetRanges: Array[OffsetRange],
                  htableName: String, batchTime: Time): Unit = {
    val hbaseConf = HBaseConfiguration.create()
    val rowKey = s"${topicName}:${groupId}:${String.valueOf(batchTime.milliseconds)}"
    val put = new Put(rowKey.getBytes)
    val family = "offsets"
    for (offset <- offsetRanges) {
      put.addColumn(Bytes.toBytes(family),
        Bytes.toBytes(offset.partition.toString),
        Bytes.toBytes(offset.untilOffset.toString))
    }

    val conn = ConnectionFactory.createConnection(hbaseConf)
    try {
      val table = conn.getTable(TableName.valueOf(htableName))
      try table.put(put) finally table.close()
    } finally conn.close()
  }

  // 使用 Kafka 元数据查询分区，从 HBase 恢复每个分区的消费位置。
  def latestOffsets(topic: String, group: String, tableName: String,
                    params: Map[String, Object]): Map[TopicPartition, Long] = {
    val consumer = new KafkaConsumer[String, String](params.asJava)
    val partitions = try consumer.partitionsFor(topic).asScala.map(_.partition()).toList
                     finally consumer.close()
    val conn = ConnectionFactory.createConnection(HBaseConfiguration.create())
    try {
      val table = conn.getTable(TableName.valueOf(tableName))
      try {
        val prefix = s"$topic:$group:"
        val scan = new Scan().withStartRow(Bytes.toBytes(prefix + System.currentTimeMillis()))
          .withStopRow(Bytes.toBytes(prefix + "0")).setReversed(true)
        val scanner = table.getScanner(scan)
        val row = try Option(scanner.next()) finally scanner.close()
        partitions.map { id =>
          val bytes = row.flatMap(r => Option(r.getValue(Bytes.toBytes("offsets"), Bytes.toBytes(id.toString))))
          new TopicPartition(topic, id) -> bytes.map(b => Bytes.toString(b).toLong).getOrElse(0L)
        }.toMap
      } finally table.close()
    } finally conn.close()
  }

  def main(args: Array[String]): Unit = {
    val processingInterval = 2
    val brokers = "node1:9092"
    val topics = "mykafka1"
    val groupId = "mycgHBase"
    val hbaseTableName = "kafka_offsets"
    val kafkaParams = Map[String, Object](
      "bootstrap.servers" -> brokers, "group.id" -> groupId,
      "key.deserializer" -> classOf[StringDeserializer],
      "value.deserializer" -> classOf[StringDeserializer],
      "enable.auto.commit" -> java.lang.Boolean.FALSE, "auto.offset.reset" -> "earliest")
    val sparkConf = new SparkConf().setAppName("KafkaDirectWithHBase").setMaster("local[2]")
    val ssc = new StreamingContext(sparkConf, Seconds(processingInterval))
    val fromOffsets = latestOffsets(topics, groupId, hbaseTableName, kafkaParams)
    val kafkaStream = KafkaUtils.createDirectStream[String, String](ssc, LocationStrategies.PreferConsistent,
      ConsumerStrategies.Assign[String, String](fromOffsets.keys.toList, kafkaParams, fromOffsets))

    // 这里是具体的业务逻辑(省略)

    kafkaStream.foreachRDD((rdd, btime) => {
      if (!rdd.isEmpty()) {
        println(s"*********** rdd.count = ${rdd.count()}; btime = $btime ***********")
        // 保存offset
        saveOffsets(topics, groupId, rdd.asInstanceOf[HasOffsetRanges].offsetRanges, hbaseTableName, btime)
      }
    })

    ssc.start()
    ssc.awaitTermination()
  }
}
