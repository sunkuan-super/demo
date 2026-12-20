package com.sk.streaming;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.consumer.OffsetCommitCallback;
import org.apache.kafka.common.TopicPartition;
import org.apache.spark.streaming.kafka010.CanCommitOffsets;
import org.apache.spark.streaming.kafka010.OffsetRange;
import org.junit.jupiter.api.Test;

class BatchOffsetsTest {
    private final OffsetRange[] first = {OffsetRange.create("events", 0, 2, 8),
                                         OffsetRange.create("events", 1, 6, 11)};
    private final Store store = new Store();

    private static final class Store implements CanCommitOffsets {
        final Map<TopicPartition, Long> committed = new HashMap<>();
        OffsetCommitCallback callback;
        public void commitAsync(OffsetRange[] ranges) {
            for (OffsetRange range : ranges) committed.put(range.topicPartition(), range.untilOffset());
        }
        public void commitAsync(OffsetRange[] ranges, OffsetCommitCallback cb) {
            callback = cb;
            commitAsync(ranges);
        }
    }

    @Test void resumesAtExclusiveEndForEachPartitionWithSimulatedStore() {
        new BatchOffsets().process(first, () -> assertTrue(store.committed.isEmpty()), store);
        assertEquals(8L, store.committed.get(first[0].topicPartition()));
        assertEquals(11L, store.committed.get(first[1].topicPartition()));
        long next = store.committed.get(first[0].topicPartition());
        OffsetRange[] second = {OffsetRange.create("events", 0, next, 13)};
        new BatchOffsets().process(second, () -> assertEquals(8L, second[0].fromOffset()), store);
        assertEquals(13L, store.committed.get(first[0].topicPartition()));
    }

    @Test void failedBatchBlocksLaterOffsets() {
        BatchOffsets progress = new BatchOffsets();
        assertThrows(IllegalArgumentException.class, () -> progress.process(first,
            () -> { throw new IllegalArgumentException(); }, store));
        assertThrows(IllegalStateException.class, () -> progress.process(first, () -> fail(), store));
        assertTrue(store.committed.isEmpty());
    }

    @Test void asynchronousFailureStopsFollowingBatch() {
        BatchOffsets progress = new BatchOffsets();
        progress.process(first, () -> {}, store);
        store.callback.onComplete(null, new IllegalStateException("test"));
        assertThrows(IllegalStateException.class, () -> progress.process(first, () -> fail(), store));
    }
}
