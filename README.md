# Apartment Management

Spring Boot 3 + Thymeleaf + PostgreSQL app for tracking tenants and their monthly rent.
The owner signs in to the dashboard; each tenant signs in to see their own balance.

## Configuration

Secrets come from environment variables. The app refuses to start if a required one is missing.

| Variable              | Required | Default                                       | Purpose                                  |
| --------------------- | -------- | --------------------------------------------- | ---------------------------------------- |
| `DB_PASSWORD`         | yes      | none                                          | PostgreSQL password                      |
| `ADMIN_PASSWORD_HASH` | yes      | none                                          | BCrypt hash of the owner/admin password  |
| `DB_URL`              | no       | `jdbc:postgresql://localhost:5432/apartment_db` | JDBC URL                                 |
| `DB_USERNAME`         | no       | `postgres`                                    | PostgreSQL user                          |
| `ADMIN_USERNAME`      | no       | `owner`                                       | Owner/admin login name                   |

### Creating the admin password hash

Requires Python 3 and the `bcrypt` package (`python3 -m pip install bcrypt`):

```bash
python3 -c "import bcrypt,getpass; print(bcrypt.hashpw(getpass.getpass().encode(), bcrypt.gensalt(10)).decode())"
```

Paste the output as `ADMIN_PASSWORD_HASH`. Wrap it in single quotes in shell and `.env` files,
because the `$` characters in the hash would otherwise be treated as variable references.

## Running locally

```bash
cd apartment
DB_PASSWORD='your-db-password' ADMIN_PASSWORD_HASH='$2b$10$...' mvn spring-boot:run
```

Then open http://localhost:8082/login.
