# Campus Lost-and-Found Management System

CS342 Visual Programming group project. Java Swing + JDBC (SQLite).
Students report lost or found items, search them and claim found items.
An admin manages reports and approves or rejects claims.

## Requirements

- JDK 17 or newer
- Two library files in the `lib` folder:
  - [sqlite-jdbc-3.46.0.0.jar](https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.46.0.0/sqlite-jdbc-3.46.0.0.jar) (Apache 2.0 licence)
  - [slf4j-api-1.7.36.jar](https://repo1.maven.org/maven2/org/slf4j/slf4j-api/1.7.36/slf4j-api-1.7.36.jar) (MIT licence)
    installed Within /Lib
## Run

Open this folder in your IDE, add both jar files to the project libraries,
then run `LostFoundApp`.

- **IntelliJ IDEA:** File > Project Structure > Libraries > + > Java
- **NetBeans:** Project Properties > Libraries > Add JAR/Folder
- **Eclipse:** right-click each jar > Build Path > Add to Build Path

Or from a terminal inside this folder:

```
javac -d out src/*.java
java -cp "out;lib/*" LostFoundApp      (Windows)
java -cp "out:lib/*" LostFoundApp      (macOS / Linux)
```

## Accounts

- **Admin (demo only):** ID `admin`, password `admin123`
- **Student:** click **Register** on the login window

## Database

`campus_lostfound.db` is created on your computer on first run. Each person
has their own copy, so test data is not shared. `database.sql` shows the
tables: `students`, `item_categories`, `items`, `claims`.

## Rules

- No claims on returned items
- One pending claim per student per item
- An item becomes Returned only when a claim is approved
- Phone numbers and private item details are shown to the admin only

## Files

| File | Job |
|---|---|
| `src/LostFoundApp.java` | All windows, buttons and input checks |
| `src/DatabaseManager.java` | SQL, login and rules |
| `src/Student.java`, `Item.java`, `Claim.java` | Hold one record each |

## Working together

1. Get the latest changes (**Fetch**, then **Pull**) before you start editing.
2. Tell the group which part you are editing.
3. Compile and run before you commit.
4. Commit small changes with a clear message, then **Push**.
5. If you change a table, update `database.sql` too, and tell everyone to
   delete their `campus_lostfound.db`.
6. Use made-up names, IDs and phone numbers for testing.
7. Never upload database files or anyone's real student ID or phone number.
