
package com.ankita.accountavailability;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ConcurrentRegistrationTest {

    private static final String URL =
            "http://localhost:8080/api/users/register";

    private static final int TOTAL_REQUESTS = 10;

    private static final HttpClient CLIENT =
            HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {

        System.out.println("====================================");
        System.out.println("  CONCURRENT REGISTRATION TESTING");
        System.out.println("====================================");

        // Generate a unique ID for every test run
        String runId = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8);

        System.out.println("Test Run ID: " + runId);

        // TEST 1: Same username, different emails
        runTest("USERNAME UNIQUENESS TEST", true, runId);

        System.out.println("\n");

        // TEST 2: Different usernames, same email
        runTest("EMAIL UNIQUENESS TEST", false, runId);

        System.out.println("\n====================================");
        System.out.println("       ALL TESTS COMPLETED");
        System.out.println("====================================");
    }

    private static void runTest(
            String testName,
            boolean sameUsername,
            String runId) throws Exception {

        System.out.println("\n===== " + testName + " =====");

        ExecutorService executor =
                Executors.newFixedThreadPool(TOTAL_REQUESTS);

        CountDownLatch ready =
                new CountDownLatch(TOTAL_REQUESTS);

        CountDownLatch start =
                new CountDownLatch(1);

        List<Future<Integer>> results = new ArrayList<>();

        // Generate unique test data for this run
        String commonUsername = "raceuser" + runId;
        String commonEmail = "same" + runId + "@gmail.com";

        for (int i = 0; i < TOTAL_REQUESTS; i++) {

            final int requestNumber = i;

            Future<Integer> future = executor.submit(() -> {

                try {

                    ready.countDown();

                    // Wait until all threads are ready
                    start.await();

                    String username;
                    String email;

                    if (sameUsername) {

                        // Test 1: Same username, different emails
                        username = commonUsername;
                        email = "race" + runId
                                + requestNumber + "@gmail.com";

                    } else {

                        // Test 2: Different usernames, same email
                        username = "emailrace" + runId
                                + requestNumber;

                        email = commonEmail;
                    }

                    String json = """
                            {
                                "username": "%s",
                                "email": "%s",
                                "password": "SecurePassword123"
                            }
                            """.formatted(username, email);

                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create(URL))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(json))
                            .build();

                    HttpResponse<String> response =
                            CLIENT.send(
                                    request,
                                    HttpResponse.BodyHandlers.ofString()
                            );

                    System.out.println(
                            "Request " + requestNumber
                            + " -> Status: " + response.statusCode()
                            + " | " + response.body()
                    );

                    return response.statusCode();

                } catch (Exception e) {

                    System.out.println(
                            "Request " + requestNumber
                            + " failed: " + e.getMessage()
                    );

                    return -1;
                }
            });

            results.add(future);
        }

        // Wait until all requests are ready
        ready.await();

        System.out.println(
                "Starting " + TOTAL_REQUESTS
                + " simultaneous requests..."
        );

        // Start all threads together
        start.countDown();

        int success = 0;
        int conflict = 0;
        int other = 0;

        for (Future<Integer> result : results) {

            int status = result.get();

            if (status == 201) {
                success++;

            } else if (status == 409) {
                conflict++;

            } else {
                other++;
            }
        }

        executor.shutdown();

        System.out.println("\n----- TEST SUMMARY -----");

        System.out.println("Total Requests : " + TOTAL_REQUESTS);
        System.out.println("Successful     : " + success);
        System.out.println("Conflicts      : " + conflict);
        System.out.println("Other Responses: " + other);

        if (success == 1 && conflict == 9 && other == 0) {

            System.out.println("RESULT: PASSED");

        } else {

            System.out.println("RESULT: CHECK REQUIRED");
        }
    }
}
