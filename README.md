# Transaction Management System

A Spring Boot REST API for managing and searching banking transactions.
The project demonstrates Spring Data JPA, derived query methods, dynamic
filtering with JPA Specifications, pagination, sorting, and request
validation.

> **Project status:** The core transaction APIs and dynamic search
> implementation have been covered. DTO mapping, global exception
> handling, and some advanced filtering improvements are not yet
> implemented as part of the work completed so far.

## Table of Contents

-   [Overview](#overview)
-   [Technology Stack](#technology-stack)
-   [Project Structure](#project-structure)
-   [Transaction Entity](#transaction-entity)
-   [Repository](#repository)
-   [Implemented API Endpoints](#implemented-api-endpoints)
-   [Dynamic Filtering with JPA
    Specifications](#dynamic-filtering-with-jpa-specifications)
-   [Pagination and Sorting](#pagination-and-sorting)
-   [Validation](#validation)
-   [Running the Project](#running-the-project)
-   [Testing with Postman](#testing-with-postman)
-   [Concepts Covered](#concepts-covered)
-   [Pending / Future Improvements](#pending--future-improvements)

## Overview

The application stores banking transactions and exposes REST endpoints
to:

-   Retrieve transactions with pagination and sorting.
-   Filter transactions by transaction type.
-   Filter transactions by amount or an amount range.
-   Search using multiple optional criteria.
-   Combine filters using `AND` and `OR` logic through JPA
    Specifications.
-   Filter transactions within a date-time range.
-   Validate pagination and sorting inputs.

The main dynamic search endpoint is:

``` http
GET /api/transactions/search
```

## Technology Stack

  Technology        Purpose
  ----------------- --------------------------------------------
  Java              Application programming language
  Spring Boot       Application framework
  Spring Web        REST controllers and HTTP endpoints
  Spring Data JPA   Repository abstraction and database access
  Hibernate         JPA implementation / ORM
  PostgreSQL        Relational database
  Maven             Build and dependency management
  Postman           API testing

The code shared during this work uses the package root:

``` text
com.example.transaction_management
```

## Project Structure

The relevant structure is:

``` text
src
└── main
    ├── java
    │   └── com
    │       └── example
    │           └── transaction_management
    │               ├── controller
    │               │   └── TransactionController.java
    │               ├── entity
    │               │   └── Transaction.java
    │               ├── repository
    │               │   └── TransactionRepository.java
    │               ├── service
    │               │   └── TransactionService.java
    │               └── specification
    │                   └── TransactionSpecification.java
    └── resources
        └── application.properties
```

Your project may contain additional files, such as the Spring Boot main
application class and other configuration files.

## Transaction Entity

The `Transaction` entity represents a banking transaction and maps to
the `transactions` table.

Fields used in the project:

  -----------------------------------------------------------------------
  Field                   Java type               Description
  ----------------------- ----------------------- -----------------------
  `id`                    `Long`                  Unique transaction
                                                  identifier

  `accountNo`             `String`                Account number
                                                  associated with the
                                                  transaction

  `transactionType`       `String`                Transaction type, for
                                                  example CREDIT or DEBIT

  `amount`                `BigDecimal`            Transaction amount

  `transactionDate`       `LocalDateTime`         Date and time of the
                                                  transaction

  `description`           `String`                Transaction description
  -----------------------------------------------------------------------

The entity's Java property names are also used in Specification
expressions and sorting, for example `root.get("transactionDate")` and
`Sort.by("amount")`.

## Repository

The repository extends both `JpaRepository` and
`JpaSpecificationExecutor`:

``` java
@Repository
public interface TransactionRepository
        extends JpaRepository<Transaction, Long>,
                JpaSpecificationExecutor<Transaction> {

    List<Transaction> findByTransactionType(String type);

    List<Transaction> findByAmountGreaterThan(BigDecimal amount);

    List<Transaction> findByAmountBetween(BigDecimal min, BigDecimal max);
}
```

`JpaRepository` provides common CRUD, pagination, and sorting
functionality.

`JpaSpecificationExecutor` allows the repository to execute dynamically
constructed Specifications, including paginated Specification queries:

``` java
transactionRepository.findAll(spec, pageable);
```

The derived query methods shown above support the simple
transaction-type and amount-filter endpoints.

## Implemented API Endpoints

The controller has the class-level mapping:

``` java
@RequestMapping("/api/transactions")
```

Therefore, all endpoint URLs begin with `/api/transactions`.

### 1. Get all transactions with pagination and sorting

``` http
GET http://localhost:8080/api/transactions?page=0&size=5&sortBy=amount&direction=asc&secondarySortBy=id&secondaryDirection=asc
```

Controller defaults shown in the implementation:

  Parameter              Default
  ---------------------- ----------
  `page`                 `0`
  `size`                 `5`
  `sortBy`               `amount`
  `direction`            `asc`
  `secondarySortBy`      `id`
  `secondaryDirection`   `asc`

The service builds a `Sort` with a primary and secondary order, then
creates a `Pageable` using `PageRequest.of(page, size, sort)`.

### 2. Filter by transaction type

``` http
GET http://localhost:8080/api/transactions/filter/type?type=CREDIT
```

Uses the repository method:

``` java
findByTransactionType(type);
```

### 3. Find transactions with an amount greater than the given amount

``` http
GET http://localhost:8080/api/transactions/filter/amount?amount=2000
```

Uses:

``` java
findByAmountGreaterThan(amount);
```

### 4. Find transactions within an amount range

``` http
GET http://localhost:8080/api/transactions/filter?min=1000&max=5000
```

Uses:

``` java
findByAmountBetween(min, max);
```

The `Between` query includes both boundaries.

### 5. Dynamic search

``` http
GET http://localhost:8080/api/transactions/search
```

The following parameters are supported by the service/controller
implementation:

  Parameter     Required?   Meaning
  ------------- ----------- ----------------------------------------------
  `type`        No          Transaction type
  `accountNo`   No          Account number
  `minAmount`   No          Minimum transaction amount
  `fromDate`    No          Start date-time
  `toDate`      No          End date-time
  `page`        No          Zero-based page number; default `0`
  `size`        No          Page size; default `10`
  `sortBy`      No          Entity property to sort by; default `amount`
  `direction`   No          `ASC` or `DESC`; default `ASC`

Example with all filters:

``` http
GET http://localhost:8080/api/transactions/search?type=CREDIT&accountNo=ACC101&minAmount=5000&fromDate=2026-12-01T00:00:00&toDate=2026-12-31T23:59:59&page=0&size=10&sortBy=amount&direction=DESC
```

Date-time values use ISO format, such as `2026-12-01T00:00:00`, because
the entity property is `LocalDateTime`.

If optional filters are omitted, they are not applied. The current
date-range condition is applied only when **both** `fromDate` and
`toDate` are supplied.

## Dynamic Filtering with JPA Specifications

JPA Specifications are used to construct database predicates
dynamically. This avoids creating a separate repository method for every
possible combination of optional filters.

### Starting with an always-true Specification

``` java
Specification<Transaction> spec =
        (root, query, cb) -> cb.conjunction();
```

`cb.conjunction()` represents a predicate that is always true. It
provides a starting point to which optional conditions can be added.

### Available Specification methods

The project uses these Specification methods:

``` java
public static Specification<Transaction> hasTransactionType(String type) {
    return (root, query, cb) ->
            cb.equal(root.get("transactionType"), type);
}

public static Specification<Transaction> hasAccountNo(String accountNo) {
    return (root, query, cb) ->
            cb.equal(root.get("accountNo"), accountNo);
}

public static Specification<Transaction> hasMinimumAmount(BigDecimal amount) {
    return (root, query, cb) ->
            cb.greaterThanOrEqualTo(root.get("amount"), amount);
}

public static Specification<Transaction> hasDateRange(
        LocalDateTime fromDate,
        LocalDateTime toDate) {

    return (root, query, cb) ->
            cb.between(root.get("transactionDate"), fromDate, toDate);
}
```

### Optional filters

Each filter is added only when its request parameter is present:

``` java
if (type != null && !type.isBlank()) {
    spec = spec.and(TransactionSpecification.hasTransactionType(type));
}

if (accountNo != null && !accountNo.isBlank()) {
    spec = spec.and(TransactionSpecification.hasAccountNo(accountNo));
}

if (minAmount != null) {
    spec = spec.and(TransactionSpecification.hasMinimumAmount(minAmount));
}

if (fromDate != null && toDate != null) {
    spec = spec.and(TransactionSpecification.hasDateRange(fromDate, toDate));
}
```

### AND condition

`and()` means that all combined conditions must be true.

For example:

``` java
spec = spec.and(hasTransactionType("CREDIT"))
           .and(hasMinimumAmount(new BigDecimal("5000")));
```

Equivalent SQL logic:

``` sql
WHERE transaction_type = 'CREDIT'
  AND amount >= 5000
```

### OR condition

`or()` means that at least one of the combined conditions must be true.

For example:

``` java
spec = Specification.where(hasTransactionType("CREDIT"))
        .or(hasMinimumAmount(new BigDecimal("5000")));
```

Equivalent SQL logic:

``` sql
WHERE transaction_type = 'CREDIT'
   OR amount >= 5000
```

The AND and OR examples were covered as concepts. The main
`searchTransactions` implementation shown in this project combines its
optional filters using `AND`.

## Pagination and Sorting

### Pagination

Pagination retrieves records in smaller groups instead of returning
every matching record at once.

``` java
Pageable pageable = PageRequest.of(page, size, sort);
```

-   `page` is zero-based: page `0` is the first page.
-   `size` is the maximum number of records requested per page.
-   `Page<Transaction>` contains the page content and metadata such as
    total elements and total pages.

### Sorting

The dynamic search method supports sorting by an allowlisted entity
property:

``` java
Sort sort = direction.equalsIgnoreCase("DESC")
        ? Sort.by(sortBy).descending()
        : Sort.by(sortBy).ascending();
```

The allowed fields in the current service are:

``` java
List<String> allowedFields = List.of(
        "id",
        "accountNo",
        "transactionType",
        "amount",
        "transactionDate"
);
```

These are Java entity property names, not database column names. For
example, use `accountNo`, not a possible database column name such as
`account_no`.

## Validation

The dynamic search service validates pagination and sorting inputs
before executing the repository query.

### Page number

``` java
if (page < 0) {
    throw new IllegalArgumentException("Page number cannot be negative");
}
```

Page numbers cannot be negative because `PageRequest` uses zero-based
page indexing.

### Page size

``` java
if (size <= 0 || size > 100) {
    throw new IllegalArgumentException("Page size must be between 1 and 100");
}
```

This requires a positive page size and limits a request to 100 records
per page.

### Sorting field

``` java
if (sortBy == null || !allowedFields.contains(sortBy)) {
    throw new IllegalArgumentException("Invalid sorting field");
}
```

Only explicitly allowed entity properties can be used for sorting.

### Sorting direction

``` java
if (!direction.equalsIgnoreCase("ASC")
        && !direction.equalsIgnoreCase("DESC")) {
    throw new IllegalArgumentException("Invalid sorting direction");
}
```

Only ascending and descending directions are accepted.

### Date range

The service also checks that the start date is not after the end date:

``` java
if (fromDate != null && toDate != null
        && fromDate.isAfter(toDate)) {
    throw new IllegalArgumentException(
            "From date cannot be after to date");
}
```

The current date Specification uses `between`, which includes both the
supplied date-time boundaries.

> **Error response note:** These checks throw
> `IllegalArgumentException`. A consistent custom HTTP response body and
> status should be implemented with `@RestControllerAdvice`; that global
> exception-handling layer has not yet been covered in the work so far.

## Running the Project

1.  Install a compatible JDK and Maven.
2.  Install PostgreSQL and make sure the database server is running.
3.  Create the database configured by the application. The database name
    used in the project context is `transaction_management`.
4.  Set the PostgreSQL username and password in
    `src/main/resources/application.properties`.
5.  Run the Spring Boot application from the IDE or with Maven:

``` bash
./mvnw spring-boot:run
```

On Windows, use:

``` bash
mvnw.cmd spring-boot:run
```

If the project does not include the Maven wrapper, use:

``` bash
mvn spring-boot:run
```

The examples in this README assume the application runs on port `8080`.
Confirm `server.port` in `application.properties`.

Example configuration shape (use your own local credentials):

``` properties
spring.datasource.url=jdbc:postgresql://localhost:5432/transaction_management
spring.datasource.username=YOUR_POSTGRES_USERNAME
spring.datasource.password=YOUR_POSTGRES_PASSWORD
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
server.port=8080
```

Do not commit real database passwords or other secrets to source
control.

## Testing with Postman

Use the following requests to verify the implemented search validation.

  ---------------------------------------------------------------------------------------------
  Test                    Example query                      Expected behavior
  ----------------------- ---------------------------------- ----------------------------------
  Valid pagination        `page=0&size=10`                   Request proceeds

  Negative page           `page=-1&size=10`                  `Page number cannot be negative`

  Zero size               `page=0&size=0`                    Page-size validation error

  Negative size           `page=0&size=-5`                   Page-size validation error

  Size over limit         `page=0&size=101`                  Page-size validation error

  Valid sort field        `sortBy=amount&direction=ASC`      Request proceeds with ascending
                                                             sort

  Invalid sort field      `sortBy=wrong&direction=ASC`       `Invalid sorting field`

  Invalid sort direction  `sortBy=amount&direction=RANDOM`   `Invalid sorting direction`

  Invalid date range      `fromDate` later than `toDate`     Date-range validation error
  ---------------------------------------------------------------------------------------------

Example negative-page request:

``` http
GET http://localhost:8080/api/transactions/search?page=-1&size=10&sortBy=amount&direction=ASC
```

Make sure to use `/api/transactions/search`, not `/transactions/search`,
because the controller has `@RequestMapping("/api/transactions")`.

The exact HTTP status and JSON structure for validation failures depend
on exception handling. The service-level validation message is the
expected validation outcome.

## Concepts Covered

The following concepts have been covered during implementation and
discussion:

-   Entity mapping and repository access with Spring Data JPA.
-   Derived query methods such as `findByTransactionType`,
    `findByAmountGreaterThan`, and `findByAmountBetween`.
-   `JpaRepository` and `JpaSpecificationExecutor`.
-   JPA `Specification`.
-   `Root`, `CriteriaBuilder`, and predicate construction.
-   `cb.conjunction()` as an initial always-true predicate.
-   Optional/dynamic filters.
-   Combining Specifications with `and()` and `or()`.
-   Filtering by a minimum amount.
-   Filtering by a date-time range.
-   Pagination using `Page`, `Pageable`, and `PageRequest`.
-   Dynamic sorting with `Sort`.
-   Primary and secondary sorting in the get-all endpoint.
-   Validation of page number, page size, sorting field, sorting
    direction, and date range.
-   Testing REST endpoints using Postman.

## Pending / Future Improvements

These items were identified but were not completed as part of the work
documented so far:

1.  **DTO mapping with pagination:** Return response DTOs instead of
    exposing JPA entities directly. `Page.map()` can transform page
    content while preserving pagination metadata.
2.  **Global exception handling:** Add `@RestControllerAdvice` and
    `@ExceptionHandler` to return consistent error responses and
    appropriate HTTP status codes.
3.  **One-sided date filters:** Support `fromDate` without `toDate` and
    `toDate` without `fromDate`. Currently, the date filter is applied
    only when both values are supplied.
4.  **Date-only end boundaries:** If the API later accepts dates rather
    than date-times, consider an exclusive next-day upper boundary to
    include the entire final day without relying on `23:59:59`.
5.  **More complete validation:** Consider validating date parameter
    formats and any additional business rules.
6.  **Testing:** Add automated tests for Specification combinations,
    pagination, sorting, and invalid input.
7.  **Advanced JPA topics:** Joins, subqueries, projections,
    aggregation, indexing, and query performance can be studied
    separately.

------------------------------------------------------------------------

## Example: Full dynamic search request

``` http
GET http://localhost:8080/api/transactions/search?type=CREDIT&accountNo=ACC101&minAmount=5000&fromDate=2026-12-01T00:00:00&toDate=2026-12-31T23:59:59&page=0&size=10&sortBy=amount&direction=DESC
```

This request asks the application to:

1.  Match CREDIT transactions.
2.  Match account `ACC101`.
3.  Require an amount of at least 5000.
4.  Restrict transaction date-time to the supplied range.
5.  Return the first page with up to 10 records.
6.  Sort the matching records by amount in descending order.

The optional filters are combined using AND in the current search
implementation.
