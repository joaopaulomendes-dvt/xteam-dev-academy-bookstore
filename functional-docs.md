# Functional Documentation

Purpose-built for the Product Owner, this document captures every business rule, domain expectation, and known edge case for the Bookstore API’s four core book operations: **Create**, **List**, **Get**, and **Discontinue**. It is derived directly from the current code (primarily `BookController`, `BookService`, and the static `Category` helper).

## Domain Snapshot
### Book model
- **Identity**: Mongo `_id` stored as a hex string in `Book.id`.
- **Metadata**: title, author, description, language, publisher, publisher date.
- **Categorization**: `categoryId` mapped against the hard-coded `Category.STATIC_CATEGORIES` list (`Fiction`, `Non-Fiction`, `Science`, `Biography`, `Children`, `Programming`).
- **Lifespan**: `active` flag (defaults `true`), `inactiveDate` carries the timestamp when the book was discontinued.
- **Inventory**: `quantity`, defaults to `0` whenever the document omits it.

### Categories
- Stored only in code (`Category.STATIC_CATEGORIES`) and initialized in `mongo-init/01-init-bookstore.js` for reference, but the service never reads from that Mongo collection.
- Only exact name matches (case sensitive) are valid inputs; no fallback list or discovery exists.

## Operational Flow
```
  HTTP Request
      │
      ▼
  BookController (validates required bits)
      │
      ▼
  BookService (listBooks / upsertBook / getBook)
      │
      ▼
  MongoDB (insert/find/update per call)
```

Every controller call instantiates `BookService`, which in turn opens a new `MongoClient` for each operation and closes it immediately after `listBooks`, `upsertBook`, or `getBook`. There is no connection pooling or retry logic; exceptions propagate as runtime failures.

## Create Book (`POST /api/books`)
```
Request body                         ↓
├ title (required)                    │
├ author (optional)                   │
├ categoryId (optional string)        │
├ quantity (optional, defaults 0)     │
├ description, language, publisher    │
├ inactiveDate, publisherDate         │
└ active flag (defaults true)         ▼
                                     BookService.upsertBook (id=null)
                                     ├ generates ObjectId
                                     ├ maps category via validateCategory()
                                     └ inserts document with every field
```
- **Mandatory data**: only `title` is enforced. Every other field may be null, but the API still writes it into Mongo (set as null). A missing `title` returns `404` (not the usual `400`).
- **Category validation**: calls `validateCategory(categoryId)` which loops static categories and returns the matching object. If no match is found, `validateCategory` returns `null`, and the code immediately calls `.getId()`, throwing an NPE and aborting the operation. Therefore **only the six static names** can ever succeed, and typos or casing errors crash the request.
- **Quantity**: stored as provided; there is no enforcement of non-negativity.
- **Active/inactive semantics**: the `active` flag is taken from the request and stored as-is.
- **Outcome**: inserts a document that mirrors the DTO, including defaults/nulls and the newly generated `_id`. Response always returns `201 Created` with the `Book` DTO.

## List Books (`GET /api/books?category=<name>`)
```
GET /books?category=Programming   → Controller → BookService.getBookList("Programming")
                                           ↓
                                     listBooks() → Mongo find() → map all docs
                                           └── in-memory filter when categoryId matches static id
```
- **Full scan**: `listBooks()` streams the entire `books` collection and maps each document to a `Book` instance; there is no pagination or sorting.
- **Category filter**: when the `category` query string is present, `getBookList` resolves the category name into an ID by iterating `STATIC_CATEGORIES`. The filter runs **after** retrieving all books.
  * If the name matches (case-sensitive) one of the six categories, only books whose `categoryId` equals that static ID are returned.
  * If the category name is unknown, the method **falls back to returning the full list** with no error.
- **Default values**: documents lacking `quantity`, `categoryId`, or `active` fields receive defaults (`0`, `0`, and `false` respectively).

## Get Book (`GET /api/books/single?id=<id>&name=<title>&author=<author>`)
ASCII flow:
```
Controller layers request per parameter:
╔════════════════╗
║ Query Params   ║
║ name? id? author?║
╚════════════════╝
        │
        ▼
     author? ↴ (throws RuntimeException: “Filtering by author is not implemented yet”)
        │
        ▼
     name? → listBooks() → find first title match (exact string equality)
        │
        ▼
     id? → listBooks() → find first ID match (uses `==` between strings)
```
- **Author path**: immediately throws a `RuntimeException`, so any call containing `author` fails; the endpoint is only stubbed.
- **Name lookup**: iterates all books (via `listBooks()`) and returns the first `Book` whose `title.equals(name)`; case sensitive.
- **ID lookup**: loops again but compares `Book.id == Id` (reference equality). Because two distinct strings, even with identical contents, are unequal, the comparison **never succeeds** in practice. The endpoint always ends up returning the last matched book from the previous checks or `null` if neither field matched.
- **Response**: always `200 OK`, returning the `Book` (or `null`) in the body.

## Discontinue Book (`PUT /api/books`)
```
PUT body                         ↓
├ id (required)                   │
├ quantity                       │
└ active (true/false)            ▼
                                 BookService.upsertBook(id != null)
                                      ├ sets `inactiveDate = new Date()` if `active` false
                                      ├ builds doc with `_id`, `quantity`, `active`, `inactiveDate`
                                      └ performs `coll.updateOne({ _id }, { $set: doc })`
```
- **Required fields**: only the `id` is checked (returns `404` otherwise); `quantity` and `active` follow.
- **Inactive timestamp**: whenever `active` flips to `false`, the method overrides `inactiveDate` with the current timestamp (even if the request provided a different date).
- **Update document**: the `$set` document includes `_id`, which is immutable in Mongo, so the update fails at the database layer yet the controller still returns `201 Created` with the `Book` DTO.
- **Partial updates**: only `quantity`, `active`, and `inactiveDate` fields are touched. Every other property stays at its previous value because they are not part of the `$set` partial update.
- **Outcome**: there is no explicit “deleted” flag or removal. The model uses `active = false` plus `inactiveDate` to signal discontinuation, but the update currently never commits—no actual status change occurs.

## Business Rules Summary
1. `title` is the **only required input** during creation; everything else is optional but still written to the database even if `null`.
2. Categories are restricted to the six hard-coded names. Any mismatch yields either a fallback to “all books” (during listing) or a `NullPointerException` (during creation) because `validateCategory` returns `null` but the code assumes a value.
3. All read operations load the entire collection and filter in memory rather than pushing predicates to Mongo. There is no pagination, sorting, or projection.
4. The inactive workflow is modeled via `active` flags and `inactiveDate`, but the update flow cannot persist due to the `_id` field inside the `$set` document.
5. Controller validation returns `404 Not Found` when mandatory fields are missing, even though the request is malformed; there is no `400 Bad Request` handling.

## Edge Cases & Known Gaps for the Product Owner
- **Author filtering**: endpoint is stubbed—passing `author` throws `RuntimeException` and fails the request (no graceful error message).
- **ID lookup**: string identity comparison prevents any match; retrieving by `id` never succeeds.
- **Update never persists**: `$set` includes `_id`, so Mongo rejects the update document entirely. The API responds `201` even though nothing changed.
- **Category typos**: mismatched casing results in silently returning every book, and creation will crash if invalid because `validateCategory` is not null-safe.
- **Quantities missing**: when a document lacks `quantity`, `categoryId`, or `active`, defaults are inserted (`0`, `0`, and `false` respectively). The API never marks these issues explicitly.
- **Discontinue semantics**: because updates fail, `active` flag cannot actually be toggled, so inventory remains unchanged even while clients believe a book was discontinued.
- **No retries or error handling**: every Mongo operation is unguarded; network/DB failures propagate runtime errors with no recovery.

## Recommendations for Functional Improvements
1. **Fix ID comparison**: switch to `equals()` so `GET /books/single?id=` returns the requested record.
2. **Handle invalid categories safely**: `validateCategory` should return `Optional` or throw a controlled `BadRequest` with a friendly message when the category is invalid; listing should reject typos rather than falling back to all books.
3. **Complete author filtering**: implement the filter (or remove the query parameter) to stop runtime exceptions.
4. **Correct discontinue update**: remove `_id` from the `$set` document and verify the update actually persists so `active`/`inactiveDate` are reliable.
5. **Add response codes**: return `400` for malformed requests (missing title or id) and `404` when updates or lookups cannot find a record.

## Glossary & References
- `BookController.java`: orchestrates HTTP verbs, delegates to `BookService`, returns `200`/`201` for almost every outcome.
- `BookService.listBooks()`: core read loop iterating over `MongoCollection.find()` (no filters).
- `BookService.upsertBook(...)`: dual-purpose create/update logic centralized around `MongoCollection.insertOne` / `updateOne`.
- `Category.STATIC_CATEGORIES`: canonical list of categories used everywhere.
- `mongo-init/01-init-bookstore.js`: seeds the categories collection, but it is never read at runtime.

Feel free to use this document as the master reference when crafting the future functional spec change. Once the missing CLI is available, we can scaffold an OpenSpec change (proposal/spec/design/tasks) that captures these rules and the remediation work.
