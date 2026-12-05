# Campus Lost-and-Found Management System (CS342)

Java Swing + JDBC (SQLite) course group project for reporting lost/found items, searching listings, and managing claims.

## Files in `src/`

- `LostFoundApp.java` — UI windows, buttons, and input checks
- `DatabaseManager.java` — SQL queries, login, and claim/item rules
- `Claim.java`, `Item.java`, `Student.java` — Data models

Also in the project:
- `database.sql` — Database tables (`students`, `item_categories`, `items`, `claims`)

## How to Run

Needs JDK 17+ and the two JARs in `lib/` (`sqlite-jdbc-3.46.0.0.jar` and `slf4j-api-1.7.36.jar`):

```bash
javac -d out src/*.java
java -cp "out;lib/*" LostFoundApp    # Windows
java -cp "out:lib/*" LostFoundApp    # macOS / Linux
```
Feel free to read through the files, check what is missing or needs tweaking, and send notes, screenshots, or feedback however is easiest.
I am handling the updates and building the final zip for Blackboard from my side.

Admin login (local testing): admin / admin123.
