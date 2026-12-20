package com.sk.streaming;

import java.io.Serializable;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.spark.streaming.kafka010.CanCommitOffsets;
import org.apache.spark.streaming.kafka010.OffsetRange;

/** One instance per stream. Never acknowledge a later batch across a failed batch. */
public final class BatchOffsets implements Serializable {
    private final AtomicReference<Throwable> failure = new AtomicReference<>();

    private void checkHealthy() {
        Throwable cause = failure.get();
        if (cause != null) {
            throw new IllegalStateException("Kafka progress stopped. Restart from committed offsets.", cause);
        }
    }

    public synchronized void process(OffsetRange[] ranges, Runnable work, CanCommitOffsets stream) {
        checkHealthy();
        try {
            work.run();
            checkHealthy();
            stream.commitAsync(ranges, (offsets, error) -> {
                if (error != null) {
                    failure.compareAndSet(null, error);
                    System.err.println("Kafka offset commit failed: " + error.getClass().getSimpleName());
                }
            });
        } catch (RuntimeException | Error error) {
            failure.compareAndSet(null, error);
            throw error;
        }
    }
}
