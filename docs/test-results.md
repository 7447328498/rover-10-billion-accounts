# Concurrency Test Results

**Project:** Account Availability System  
**Date:** December 9, 2026  
**Test Type:** Concurrent Registration and Uniqueness Validation

## 1. Username Uniqueness Test

- Total simultaneous requests: 10
- Successful registrations (HTTP 201): 1
- Conflict responses (HTTP 409): 9
- Unexpected responses: 0
- Result: PASSED

## 2. Email Uniqueness Test

- Total simultaneous requests: 10
- Successful registrations (HTTP 201): 1
- Conflict responses (HTTP 409): 9
- Unexpected responses: 0
- Result: PASSED

## 3. Test Summary

Both tests confirmed that when 10 simultaneous registration requests
attempt to claim the same username or email, only one registration
succeeds and the remaining requests receive HTTP 409 Conflict.

This demonstrates that the prototype correctly enforces username
and email uniqueness under the tested concurrent conditions.

## 4. Test Environment

- Backend: Java and Spring Boot
- Database: PostgreSQL
- Cache: Redis
- Test execution: Local development environment
- Concurrent requests per test: 10

## 5. Scope and Limitations

These results represent a local concurrency test with 10 simultaneous
requests per test scenario.

They do not establish performance, throughput, or reliability at
10 billion accounts or production scale. Large-scale capacity,
distributed transactions, and multi-region consistency require
separate implementation, benchmarking, and validation.
