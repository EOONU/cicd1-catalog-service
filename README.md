## JPQL & JPA Relationships Lab

This lab adds JPQL queries, a Category entity, and a many-to-one relationship between Product and Category.

### GET endpoints

- `GET /products`
- `GET /products/{id}`
- `GET /products/min-price?price=100`
- `GET /products/by-category?name=Computers`
- `GET /products/max-price?price=50` (optional)

### POST endpoint

`POST /products`

Example request:

```json
{
  "name": "Keyboard",
  "price": 79.99,
  "categoryId": 2
}
```

Replace `2` with an existing Category ID.

The service validates `categoryId`, loads the matching Category from the database, and saves the new Product with that relationship.

### Database

- H2 database: `catalogdb`
- Tables: `PRODUCTS`, `CATEGORIES`
- Relationship: Product `@ManyToOne` Category
- SQL JOIN: `products.category_id = categories.id`
- JPQL JOIN: `JOIN p.category c`

The Order microservice remains unchanged.

## Lab 9 - Mockito and MockMvc

The `lab9-testing` branch adds tests to the existing Catalog application. The
project keeps Spring Boot 4.1.1 and Java 21. Its default branch is `master`.

### Run the tests

Use Java 21 as the project SDK and `JAVA_HOME`. From the Catalog project root
in PowerShell, run just the two Lab 9 classes:

```powershell
.\mvnw.cmd '-Dtest=ProductServiceTest,ProductControllerTest' test
```

Run the complete project test suite and build:

```powershell
.\mvnw.cmd clean verify
```

In IntelliJ, reload Maven after opening the project. Run each test class using
its class-level gutter icon, or use Maven > Lifecycle > test/verify for the full
suite.

Verified on 10 December 2026: the focused run passed all 10 new tests (eight
required and two optional). `clean verify` passed all 11 project tests, including
the existing application context test, with zero failures, errors or skips.

`ProductServiceTest` uses `MockitoExtension`, `@Mock` and `@InjectMocks` to test
the real service with two mock repositories. `ProductControllerTest` uses Boot
4's `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` and
`@MockitoBean` to test the real controller and MVC request handling with a mock
service. These two classes do not start a web server or use a database. The
existing `Cicd1CatalogServiceApplicationTests` loads the full Spring application
and uses its configured embedded H2 database.

### Test coverage

| Class | Required tests |
| --- | --- |
| `ProductServiceTest` | Matching minimum-price list; empty list; product creation with an existing category; HTTP 400 for an unknown category without saving |
| `ProductControllerTest` | Minimum-price JSON response; HTTP 400 for a missing price without calling the service; category and nested JSON; HTTP 201 and JSON for product creation |

Both optional challenges are also covered. `rejectsMissingCategoryId` expects
HTTP 400 because creation requires a category ID, and verifies that neither
repository is called. `invalidPriceReturnsBadRequest` sends `price=abc`, expects
HTTP 400 because Spring cannot convert it to `BigDecimal`, and verifies that
the service is never called.

### Reflection answers

1. **What is the difference between `@Mock` and `@MockitoBean`?**
   `@Mock` creates a Mockito mock for a plain unit test; `@InjectMocks` supplies
   it to the real service without starting Spring. `@MockitoBean` registers or
   replaces a bean with a Mockito mock in the test's Spring application context,
   allowing the MVC slice to inject the mock service into the real controller.

2. **Why does `ProductServiceTest` mock two repositories?**
   `ProductService` depends on `ProductRepository` for product queries and saving,
   and on `CategoryRepository` to resolve the requested category. Mocking both
   satisfies its constructor and lets creation succeed or fail predictably
   without a database.

3. **Why is HTTP 200 alone insufficient for the minimum-price endpoint?**
   A request could return 200 with an empty list or the wrong JSON. The test also
   checks the returned product, price and list length, then verifies that the
   exact converted `BigDecimal` parameter reached the expected service method.

4. **Why verify that `save()` is never called for an unknown category?**
   The test must prove that rejecting the category prevents a write. Checking
   only the exception could miss a product being saved before the error is thrown.

5. **Would these tests detect an incorrect JPQL JOIN?**
   No. The service tests replace the repositories, and the MVC tests replace the
   service, so neither executes the query. A repository integration test such
   as `@DataJpaTest`, with persisted categories/products and the real repository,
   is needed to verify the JOIN, filtering and ordering against a database.

References: [Spring MVC slice testing](https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html)
and [Spring's `@MockitoBean`](https://docs.spring.io/spring-framework/reference/testing/annotations/integration-spring/annotation-mockitobean.html).
