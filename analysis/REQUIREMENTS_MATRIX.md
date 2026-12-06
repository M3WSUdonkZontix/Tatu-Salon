# Матрица 38 заданий — 03.12.2026

В отчётах оформлены 14 + 12 + 12 заданий. 36 заданий имеют полный доступный технический результат. В УП.01.02 №7 и №10 подготовлены фактические протоколы и материалы передачи; обмен с другим студентом не подтверждён.

| Практика | № | Требование | Статус | Подтверждение |
|---|---:|---|---|---|
| УП.02.01 | 1 | Описание салона; выбрать 3–5 новых функций и указать взаимодействия. | Выполнено и подтверждено | documentation/diagrams/architecture.png; SPEC_DECISIONS.md |
| УП.02.01 | 2 | Функциональные/нефункциональные требования к выбранным функциям. | Выполнено и подтверждено | reports/UP_02.01.docx: FR1–FR4, NFR1–NFR3 |
| УП.02.01 | 3 | Построить реальную диаграмму UI → REST → сервисы → PostgreSQL и внутренних вызовов. | Выполнено и подтверждено | documentation/diagrams/architecture.png; ApiController/SalonService/DatabaseManager |
| УП.02.01 | 4 | Показать прямой вызов бизнес-сервиса внутри сервера, без HTTP. | Выполнено и подтверждено | ScheduleRules.java; ScheduleRulesTest.java |
| УП.02.01 | 5 | Реальный HTTP/JSON-обмен клиента с сервером. | Выполнено и подтверждено | ApiClient.java; application/tests/api-results.json |
| УП.02.01 | 6 | Интеграционные прогоны с данными, ошибками, правами. | Выполнено и подтверждено | application/tests/api-results.json; surefire/DatabaseResilienceTest |
| УП.02.01 | 7 | Найти логическую ошибку в отдельном учебном примере, исправить её. | Выполнено и подтверждено | application/tests/debug/OverlapDebug.java; regression.txt |
| УП.02.01 | 8 | Breakpoints, watch и значения переменных. | Выполнено и подтверждено | application/tests/debug: полный журнал jdb; screenshots/UP_02.01/08_debug_protocol.jpg |
| УП.02.01 | 9 | Включить журналирование, воспроизвести сбой и объяснить причину. | Выполнено и подтверждено | application/tests/maven-test-23.log; package-first/restart.json; ErrorHandler.java |
| УП.02.01 | 10 | 5–7 сценариев новых функций. | Выполнено и подтверждено | reports/UP_02.01.docx: N1–N7 |
| УП.02.01 | 11 | Реальные модульные тесты новых функций. | Выполнено и подтверждено | application/tests/surefire; junit-summary.json |
| УП.02.01 | 12 | Провести тестирование, записать дефекты и повторный прогон. | Выполнено и подтверждено | application/tests/handoff/DEFECTS.md; API/JUnit; готовый EXE |
| УП.02.01 | 13 | Инспекция имён, форматирования, читаемости, SOLID. | Выполнено и подтверждено | application/source/config/checkstyle.xml; PortfolioView.java; inspection в DOCX |
| УП.02.01 | 14 | Запустить статический анализ и исправить замечания. | Выполнено и подтверждено | application/tests/checkstyle-before; checkstyle-after |
| УП.01.02 | 1 | Создать модуль доступа к БД для тату-салона на стороне сервера. | Выполнено и подтверждено | DatabaseManager.java; application/tests/DATA_ACCESS_MODULE.md |
| УП.01.02 | 2 | Разобрать синтаксическую SQL-ошибку, логическую JOIN/выборки и ошибку выполнения. | Выполнено и подтверждено | application/tests/database/sql_checks.log; SQLSTATE и JOIN |
| УП.01.02 | 3 | Обработка SQLException/целостности и ограниченный retry при потере связи. | Выполнено и подтверждено | DatabaseManager.java; ErrorHandler.java; DatabaseResilienceTest.java |
| УП.01.02 | 4 | План: модульные, интеграционные, функциональные, нефункциональные, регрессионные проверки; по 2 сценария на уровень. | Выполнено и подтверждено | reports/UP_01.02.docx: пять уровней по два сценария |
| УП.01.02 | 5 | 20 кейсов: ID, предусловие, шаги, ожидание, статус; ≥5 негативных. В этом задании статус оставить пустым. | Выполнено и подтверждено | reports/UP_01.02.docx: F01–F20, статусы пусты; handoff/TEST_CASES.md |
| УП.01.02 | 6 | 10 кейсов устойчивости: разрыв транзакции, конкуренция, timeout, исчерпание пула и др. Статус оставить пустым. | Выполнено и подтверждено | reports/UP_01.02.docx: R01–R10, статусы пусты; handoff/TEST_CASES.md |
| УП.01.02 | 7 | Обменяться приложением и кейсами с другим студентом и проверить его проект. | Техническая часть подтверждена; внешний обмен не подтверждён | application/tests/handoff/TEST_PROTOCOL.md; 61 API и SQL/JUnit; внешний участник не подтверждён |
| УП.01.02 | 8 | Измерить JOIN/GROUP BY с EXPLAIN ANALYZE; проверить стиль SQL. | Выполнено и подтверждено | database/setup/performance_checks.sql; application/tests/database/performance.log |
| УП.01.02 | 9 | Проверить SQL-инъекции и hardcoded-доступы на разрешённой тестовой БД. | Выполнено и подтверждено | application/tests/api-results.json; параметризованные запросы; проверка секретов |
| УП.01.02 | 10 | Передать материалы второму студенту и получить независимые результаты своего приложения. | Техническая часть подтверждена; внешний обмен не подтверждён | application/tests/handoff: комплект и контрольные суммы; внешний обмен не подтверждён |
| УП.01.02 | 11 | Свести результаты заданий 7/8: причины, исправления, повторная проверка. | Выполнено и подтверждено | application/tests/handoff/DEFECTS.md; Checkstyle, JUnit, повторная сборка |
| УП.01.02 | 12 | Классификация уязвимостей БД и меры устранения по заданию 9. | Выполнено и подтверждено | reports/UP_01.02.docx: классификация; AuthService/SessionUser/миграции |
| UP_BD | 1 | Изучить ТЗ и учебную документацию; написать предметный вывод. | Выполнено и подтверждено | analysis/ANALYSIS_OLD_REPORTS.md; reports/UP_BD.docx: вывод анализа |
| UP_BD | 2 | Анализ предметной области; функциональные/нефункциональные требования в приложении А. | Выполнено и подтверждено | reports/UP_BD.docx: предметная область; приложение А |
| UP_BD | 3 | ER-диаграмма и описание применения каждой сущности в ПО. | Выполнено и подтверждено | documentation/diagrams/er_core.png; er_aux.png; 13 сущностей |
| UP_BD | 4 | Физическая модель: поля, типы, ограничения. | Выполнено и подтверждено | analysis/DATABASE_COLUMNS.json; 13 физических таблиц в DOCX |
| UP_BD | 5 | Создать таблицы/связи/данные; прокомментировать SQL; журнал ошибок и исправлений. | Выполнено и подтверждено | database/migrations/V1/V2; application/tests/database/sql_checks.log |
| UP_BD | 6 | Интеграция БД в UI и логическая целостность по сценарию салона. | Выполнено и подтверждено | ApiClient/SalonService/DatabaseManager; screenshots/UP_BD/06_history.jpg |
| UP_BD | 7 | Хранимая процедура с разграничением прав и триггер события. | Выполнено и подтверждено | V2__practice_procedure.sql; record_appointment_status; sql_checks.log |
| UP_BD | 8 | Создать иерархию ролей БД, объяснить права и выполнить наследование. | Выполнено и подтверждено | database/setup/practice_roles.sql; application/tests/database/roles_setup.log |
| UP_BD | 9 | Отозвать возможность менять отдельный столбец и доказать запрет. | Выполнено и подтверждено | practice_checks.sql: GRANT, REVOKE, 42501 и has_column_privilege |
| UP_BD | 10 | Вывести роли/права системными представлениями; экспорт globals; листинг файла. | Выполнено и подтверждено | database/backup/globals.sql; schema_with_acl.sql; pg_roles/права |
| UP_BD | 11 | Автоматическое блокирование при подозрительной активности. | Выполнено и подтверждено | AuthService.java; 5 попыток/5 минут; application/tests/api-results.json |
| UP_BD | 12 | План рисков и расчёт; настройка резервного копирования. | Выполнено и подтверждено | database/backup; Backup-Local.ps1; Restore-ToNewDatabase.ps1; restore_verification.json |
