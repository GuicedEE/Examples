@com.guicedee.kafka.KafkaConnectionOptions(
        value = "kotlin-kafka",
        bootstrapServers = "127.0.0.1:9092",
        groupId = "kotlin-example",
        enableAutoCommit = false,
        maxPollRecords = 1,
        acks = "all")
package com.guicedee.examples.kotlin.kafka;
