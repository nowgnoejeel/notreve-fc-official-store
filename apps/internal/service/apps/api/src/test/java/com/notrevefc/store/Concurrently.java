package com.notrevefc.store;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.springframework.test.web.servlet.ResultActions;

public final class Concurrently {

    private Concurrently() {
    }

    /** 같은 요청을 동시에 보내고 응답 상태를 모은다. */
    public static List<Integer> send(int requests, Request request) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Integer> statuses = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(requests)) {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                futures.add(executor.submit(() -> {
                    start.await();
                    return request.send().andReturn().getResponse().getStatus();
                }));
            }
            start.countDown();
            for (Future<Integer> future : futures) {
                statuses.add(future.get());
            }
        }
        return statuses;
    }

    public interface Request {

        ResultActions send() throws Exception;
    }
}
