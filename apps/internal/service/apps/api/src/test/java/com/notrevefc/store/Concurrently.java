package com.notrevefc.store;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

public final class Concurrently {

    private Concurrently() {
    }

    /** 같은 요청을 동시에 보내고 응답 상태를 모은다. */
    public static List<Integer> send(int requests, Request request) throws Exception {
        return call(requests, () -> request.send().andReturn().getResponse().getStatus());
    }

    /** 요청마다 0부터 시작하는 번호를 받아 서로 다른 요청을 동시에 보내고, 번호 순서로 응답을 모은다. */
    public static List<MockHttpServletResponse> send(int requests, NumberedRequest request) throws Exception {
        return call(requests, number -> request.send(number).andReturn().getResponse());
    }

    /** 같은 작업을 동시에 실행하고 결과를 모은다. 하나라도 예외로 끝나면 실패한다. */
    public static <T> List<T> call(int times, Callable<T> task) throws Exception {
        return call(times, number -> task.call());
    }

    private static <T> List<T> call(int times, NumberedTask<T> task) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<T> results = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(times)) {
            List<Future<T>> futures = new ArrayList<>();
            for (int i = 0; i < times; i++) {
                int number = i;
                futures.add(executor.submit(() -> {
                    start.await();
                    return task.call(number);
                }));
            }
            start.countDown();
            for (Future<T> future : futures) {
                results.add(future.get());
            }
        }
        return results;
    }

    public interface Request {

        ResultActions send() throws Exception;
    }

    public interface NumberedRequest {

        ResultActions send(int number) throws Exception;
    }

    private interface NumberedTask<T> {

        T call(int number) throws Exception;
    }
}
