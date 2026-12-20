package com.sk.streaming


import org.apache.kafka.common.serialization.StringDeserializer
import org.apache.spark.SparkConf
import org.apache.spark.streaming.kafka010.{ConsumerStrategies, HasOffsetRanges, KafkaUtils, LocationStrategies, CanCommitOffsets}
import org.apache.spark.streaming.{Seconds, StreamingContext}

object KafkaDemo {
  def main(args: Array[String]): Unit = {

    val sparkConf = new SparkConf().setAppName("KafkaDemo").setMaster("local[*]")
    sparkConf.set("spark.streaming.concurrentJobs", "1")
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


    val progress = new BatchOffsets()
    val commits = kafkaDS.asInstanceOf[CanCommitOffsets]
    kafkaDS.foreachRDD { (rdd, time) =>
      val ranges = rdd.asInstanceOf[HasOffsetRanges].offsetRanges
      progress.process(ranges, () => {
        val count = rdd.count()
        if (count > 0) {
          println(s"rdd.count = $count; time = $time")
          ranges.foreach(r => println(s"${r.topic} ${r.partition} ${r.fromOffset} ${r.untilOffset}"))
        }
      }, commits)
    }

    ssc.start()
    ssc.awaitTermination()

  }
}
