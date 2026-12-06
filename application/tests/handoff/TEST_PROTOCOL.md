# Протокол проверки версии 1.0.0

Основной прогон: 01.12.2026. Завершение упаковки и проверка помощников копирования: 03.12.2026. Windows, Java 21, Spring Boot 3.5.16, PostgreSQL 18.6.

23 JUnit-теста: 0 failures, 0 errors, 0 skipped. 61 проверка API/состояния: 61 Pass. Подробные результаты ниже; строки F/R сопоставлены в отчёте УП.01.02.

| Проверка | Ожидание | Факт | Статус |
|---|---|---|---|
| Live PostgreSQL health | 200 | 200 | Pass |
| Anonymous appointment request | 401 | 401 | Pass |
| Client identity | 200 | 200 | Pass |
| Duplicate username rollback | 409 | 409 | Pass |
| Registration validation | 400 | 400 | Pass |
| SQL injection rejected | 401 | 401 | Pass |
| Foreign admin operation forbidden | 403 | 403 | Pass |
| Master search | 200 | 200 | Pass |
| Master search has one result | True | True | Pass |
| Service categories filter | 200 | 200 | Pass |
| Service filter returns requested category | True | True | Pass |
| Book a session | 201 | 201 | Pass |
| Overlap across service duration rejected | 409 | 409 | Pass |
| Adjacent interval allowed | 201 | 201 | Pass |
| Past date rejected | 400 | 400 | Pass |
| Closing-time duration rejected | 400 | 400 | Pass |
| Foreign client cannot cancel | 404 | 404 | Pass |
| Other master cannot finish | 404 | 404 | Pass |
| Client cannot finish | 403 | 403 | Pass |
| Private appointment list | 200 | 200 | Pass |
| Client cannot see foreign record | True | True | Pass |
| Review before a visit denied | 409 | 409 | Pass |
| Master finishes own session | 200 | 200 | Pass |
| Review after completed visit | 201 | 201 | Pass |
| Duplicate review denied | 409 | 409 | Pass |
| Repeat final status denied | 409 | 409 | Pass |
| History contains two states | 200 | 200 | Pass |
| Audit trigger records transition | True | True | Pass |
| Archive completed session | 200 | 200 | Pass |
| History survives archiving | 200 | 200 | Pass |
| Archived history retained | True | True | Pass |
| Client cancels own session | 200 | 200 | Pass |
| Canceled interval can be reused | 201 | 201 | Pass |
| Concurrent booking creates one session | True | True | Pass |
| Create category | 201 | 201 | Pass |
| Create service | 201 | 201 | Pass |
| Category trigger denies deletion with service | 409 | 409 | Pass |
| Price validation | 400 | 400 | Pass |
| Duration multiple validation | 400 | 400 | Pass |
| Delete unused service | 200 | 200 | Pass |
| Delete unused category | 200 | 200 | Pass |
| Create waitlist entry | 201 | 201 | Pass |
| Duplicate waitlist prevented | 409 | 409 | Pass |
| Other master cannot offer | 404 | 404 | Pass |
| Master offers time | 200 | 200 | Pass |
| Other client cannot accept | 404 | 404 | Pass |
| Client accepts offer | 200 | 200 | Pass |
| Repeated acceptance denied | 409 | 409 | Pass |
| Master uploads PNG | 200 | 200 | Pass |
| Authenticated image read | 200 | 200 | Pass |
| Image stored as normalized PNG | True | True | Pass |
| Other master cannot delete image | 404 | 404 | Pass |
| Client cannot upload image | 403 | 403 | Pass |
| Fake PNG rejected | 400 | 400 | Pass |
| Public demo salon map data | 200 | 200 | Pass |
| Map points are clearly demo | True | True | Pass |
| Latitude outside Mercator range rejected | 400 | 400 | Pass |
| Prepare lockout account | 201 | 201 | Pass |
| Five failed attempts block account | True | True | Pass |
| Correct password cannot bypass lock | 429 | 429 | Pass |
| Lock revokes existing sessions | 401 | 401 | Pass |

SQL, восстановление, Checkstyle и jdb находятся в соседних каталогах application/tests. Передаваемый комплект содержит результаты, код и контрольные суммы; личные секреты исключены.
