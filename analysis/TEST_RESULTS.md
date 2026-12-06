# Проверки версии 1.0.0

Основные прогоны: 01.12.2026. Повторная сборка и перенос копии: 03.12.2026. Все проверки выполнялись на текущем Windows x64, на собственных учебных данных и экземплярах PostgreSQL.

| Проверка | Реальный результат | Файл |
|---|---|---|
| Maven verify / JUnit | 23, failures/errors/skipped = 0 | application/tests/maven-test-23.log; surefire; junit-summary.json |
| Правила времени | 12: соседство, вложение, границы, шаг, будущий день | ScheduleRulesTest.java |
| API-клиент | 4 проверки адресов/параметров | ApiClientTest.java |
| HTTP и здоровье | 2 | HealthControllerTest.java |
| Устойчивость БД | 5: откат, timeout, блокировка, пул, разрыв открытой транзакции | DatabaseResilienceTest.java |
| HTTP и состояние | 61/61 Pass: три роли, два клиента, владение, CRUD, гонка записи, ожидание, файлы, история и блокировка | application/tests/api-results.json |
| Статический анализ | 2794 замечания исходного набора; 0 после исправлений по выбранным правилам. Состав файлов расширился | application/tests/checkstyle-before и checkstyle-after |
| Отладчик jdb | breakpoint, locals, watch; ошибочное соседство true, исправленное false; regression exit 0 | application/tests/debug |
| SQL | Реальные SQLSTATE 42601/23502/22001/23503/23514/23505/42501; JOIN; транзакции | application/tests/database/sql_checks.log |
| Роли/REVOKE | Наследование reader→editor→manager, отзыв UPDATE(base_price), разрешённый UPDATE(name), ограничение процедуры | database/setup; sql_checks.log |
| Производительность | 100000 искусственных строк: 19.704 мс Seq Scan → 4.998 мс Bitmap Index/Heap (повторный GUI-прогон 03.12). Фактический небольшой запрос: 0.359 мс | screenshots/corrected/07_pgadmin_plan_before.txt; 08_pgadmin_plan_after.txt; первоначальный performance.log сохранён |
| Backup/restore | custom dump, globals без паролей, ACL; 12 таблиц совпали по строкам и SHA-256 | database/backup; restore_verification.json |
| Перенос dump | Восстановление в другом собственном кластере: 12 совпавших таблиц | portable_restore_verification.json |
| Помощники PowerShell | Backup-Local и Restore-ToNewDatabase создали копию и новую БД с 14 public-таблицами | документация БД; work-журналы проверки |
| Чистый локальный запуск / повтор | По 2 мастера, 6 услуг, CLIENT входит после перезапуска, файл учебных аккаунтов существует | package-first.json; package-restart.json |
| EXE Windows | Настоящее окно EXE открыто с включённым runtime, сервером и PostgreSQL | screenshots/UP_02.01/11_packaged_login.jpg |
| Повтор сборки из исходников | Build-Windows.ps1 завершился 0; классы и ресурсы двух модулей совпали с поставкой | windows-repro-build.log; windows-source-correspondence.json |
| Карта JavaFX WebView | Просмотрены оба филиала и мир после исправления 3D/resize | screenshots/UP_02.01/03_map_branches.jpg; 04_map_world.jpg |

Результаты разных уровней не складываются в процент покрытия. 0 Checkstyle означает только отсутствие замечаний выбранных правил. Один EXPLAIN-замер не гарантирует ускорения при любой нагрузке. Исторические 5 тестов восстановления и 2 теста основы сохранены отдельно и не входят в итоговые 23.

Не выполнялись независимый человеческий обмен проектами, проверка на другом физическом компьютере, отдельный прогон Windows 10, публичная эксплуатация или нагрузочный аудит. Непрерывное резервирование во внешний носитель и расписание Windows автоматически не включались.

## Повторная GUI-проверка — 03.12.2026

Реальные снимки pgAdmin: схема, SQLSTATE, права/наследование, триггер, REVOKE, CALL, EXPLAIN, Backup/Restore и security_events. Восстановленная отдельная база salon_gui_restore_20261203: все 12 таблиц совпали по числу строк и SHA-256; security_events содержит 16 событий. Снимки и SQL: screenshots/corrected. Повторные JUnit (23 без ошибок и пропусков), Checkstyle (0 замечаний) и отладка IntelliJ IDEA: application/tests/ide-20261203. Прежние журналы являются результатами прежних прогонов.
