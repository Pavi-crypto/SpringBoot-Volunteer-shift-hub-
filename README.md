# Volunteer Shift Hub

Spring Boot Lab 02. A REST API for volunteer organizers and the shifts they list. One organizer can own many shifts, and each shift belongs to one existing organizer.

Built with Java 17, Spring Boot 4.1.2, Spring Data JPA, Bean Validation, PostgreSQL and Maven.

## Setup

Create the database once, using `psql` or pgAdmin. Choose your own password.

```sql
CREATE USER shift_hub WITH PASSWORD 'your-password';
CREATE DATABASE volunteer_shift_hub OWNER shift_hub;
```

Give the application the password and start it. The tables are created automatically, and the API runs on http://localhost:8080.

```powershell
$env:DB_PASSWORD="your-password"
.\mvnw.cmd spring-boot:run
```

`DB_URL` and `DB_USERNAME` can also be set if your database is not `localhost:5432/volunteer_shift_hub` with user `shift_hub`. No password is stored in this repository.

## Endpoints

| Method | Organizer profiles | Volunteer shifts | Success |
|---|---|---|---|
| POST | `/api/profiles` | `/api/listings` | 201 |
| GET | `/api/profiles` | `/api/listings` | 200 |
| GET | `/api/profiles/{id}` | `/api/listings/{id}` | 200 |
| PUT | `/api/profiles/{id}` | `/api/listings/{id}` | 200 |
| PATCH | `/api/profiles/{id}` | `/api/listings/{id}` | 200 |
| GET | `/api/profiles/search?tag=environment` | `/api/listings/search?tag=cleanup` | 200 |
| GET | | `/api/listings/by-owner/{ownerId}` | 200 |

Errors: `400` for invalid input, `404` for an unknown record or owner, `409` for a contact email that another profile uses. A list or search without matches returns `[]`.

### Examples

`POST /api/profiles`

```json
{
  "organizationName": "River Cleanup Collective",
  "email": "river-team@example.test",
  "mission": "Organizes riverside cleanups",
  "causes": ["environment"]
}
```

`POST /api/listings`

```json
{
  "title": "Riverside sorting shift",
  "description": "Saturday 09:00 at the east entrance",
  "causeTags": ["cleanup"],
  "ownerId": 1
}
```

Response, `201 Created`:

```json
{
  "id": 1,
  "title": "Riverside sorting shift",
  "description": "Saturday 09:00 at the east entrance",
  "causeTags": ["cleanup"],
  "ownerId": 1
}
```

`PATCH /api/listings/1` changes only the title:

```json
{ "title": "Riverside evening shift" }
```

## DTO decisions

- Each resource has its own create, replace, patch and response DTO. Controllers never receive or return entities.
- The database generates IDs. An `id` in a request body is ignored, and an update never changes it.
- A shift shows its organizer as `ownerId`, not as a nested object.
- **PUT** needs every editable field. A missing field returns 400.
- **PATCH** changes only the fields that are sent. **A field sent as `null` is treated as not sent, so the stored value stays.** All fields are required on the record, so PATCH cannot clear one. Blank text and empty tag lists return 400.
- PUT and PATCH can move a shift to another existing organizer through `ownerId`.
- Emails and tags are trimmed and stored in lower case. Tag search ignores letter case and matches the whole tag, so `clean` does not find `cleanup`.
- The service checks for a duplicate email, and a unique database column rejects duplicates sent at the same moment.

## Verification

Run the automated tests with `.\mvnw.cmd test`. They use in-memory H2, so PostgreSQL is not needed. Result: 13 tests, all passed.

`postman/volunteer-shift-hub.postman_collection.json` holds 24 requests with checks. Run them from top to bottom.

Checked on PostgreSQL 17.12 on 23 December 2026:

- All 24 requests in the collection gave the expected result. They cover create, list, get, replace, patch, search, owner lookup and the 400, 404 and 409 cases.
- Patching one field kept the others, including a field sent as `null`.
- 12 requests creating the same email at the same time gave one 201 and eleven 409.
- All records were the same after the application was restarted.

## Not included

Event publishing, capacity, sign-ups, cancellations, authentication, pagination and a global error handler are outside Lab 02.
