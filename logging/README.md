# Application logging

- `logback-spring.xml` sends logs to the console and to `logs/student.log`.
- Rotated files are compressed in `logs/archive/`; files rotate at 10 MB and are retained for 30 days (up to 300 MB).
- Each HTTP request is logged with its method, path, status, duration, and request ID. The ID is also returned in the `X-Request-Id` response header.
- Authentication events, student and user changes, and handled or unexpected errors are logged by the backend.
- Log level defaults to `INFO`. Change `logging.level.com.example.student` in `backend/src/main/resources/application.yml` to adjust application detail.
- Set `APP_LOGGING_DIRECTORY` to change the log output directory.

Passwords, bearer tokens, and request bodies are not written to application logs.
