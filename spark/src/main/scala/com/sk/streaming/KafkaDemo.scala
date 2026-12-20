package com.sk.streaming


import org.apache.kafka.common.serialization.StringDeserializer
import org.apache.spark.SparkConf
import org.apache.spark.streaming.kafka010.{ConsumerStrategies, HasOffsetRanges, KafkaUtils, LocationStrategies, OffsetRange}
import org.apache.spark.streaming.{Seconds, StreamingContext}

object KafkaDemo {
  def main(args: Array[String]): Unit = {

    val sparkConf = new SparkConf().setAppName("KafkaDemo").setMaster("local[*]")
    val ssc = new StreamingContext(sparkConf, Seconds("6".toInt))
    ssc.sparkContext.setLogLevel("WARN")

    val brokers = "master:9092,slave:9092,slave1:9092"

    val kafkaParams = Map[String, Object](
      "bootstrap.servers" -> brokers, "group.id" -> "KafkaDemo",
      "key.deserializer" -> classOf[StringDeserializer],
      "value.deserializer" -> classOf[StringDeserializer],
      "enable.auto.commit" -> java.lang.Boolean.FALSE, "auto.offset.reset" -> "earliest")
    val topic = Set("myKafka0")
    val consumerStrategies = ConsumerStrategies.Subscribe[String, String](topic, kafkaParams)
    val kafkaDS = KafkaUtils.createDirectStream(ssc, LocationStrategies.PreferConsistent, consumerStrategies)


    kafkaDS.foreachRDD((rdd, time) => {
      if (!rdd.isEmpty()) {
        // 打印每次接收的总数据量和时间戳
        println(s"***** rdd.count = ${rdd.count()}; time = ${time} *****")

        // 打印offset的情况(topic,partition,from,until
        val offsetRanges: Array[OffsetRange] = rdd.asInstanceOf[HasOffsetRanges].offsetRanges
        for (offset <- offsetRanges) {
          println(s"${offset.topic} ${offset.partition} ${offset.fromOffset} ${offset.untilOffset}")
        }

      }
    })

    ssc.start()
    ssc.awaitTermination()

  }
}
