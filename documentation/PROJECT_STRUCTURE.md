# Структура комплекта

```text
reports/                         ровно три итоговых DOCX
screenshots/UP_02.01/             интерфейс, отладка, JUnit, Checkstyle
screenshots/UP_01.02/             фактические планы SQL
screenshots/UP_BD/                ограничения, роли, аудит, копия
application/source/              Maven: tattoo-client и tattoo-server
application/source/tools/        воспроизводимая упаковка Windows
application/release/windows-1.0.0/TattooSalon/TattooSalon.exe
application/recovered_original/  материалы восстановления второго курса
application/tests/               API, JUnit, SQL, jdb, Checkstyle, handoff
database/migrations/             V1/V2, совпадают с ресурсами сервера
database/schema/                 материалы исходной модели
database/setup/                  SQL практики и безопасные помощники копирования
database/backup/                 проверенный учебный dump, globals и ACL
documentation/                  шесть руководств и схемы
original_reports/year_2/         два исходных отчёта Анны без изменений
original_reports/year_3/         три исходных задания/образца без изменений
analysis/                       происхождение кода, матрица и доказательства
README.md                       начало работы
```

Итоговые отчёты: UP_02.01.docx (14 заданий), UP_01.02.docx (12), UP_BD.docx (12). Общая предметная область — тату-салон. Другие студенческие проекты использованы как источники требований и оформления, их результаты не перенесены в приложение.

Реконструкция исходного приложения неполная по доступности листингов: некоторые классы восстановлены напрямую, отсутствующие компоненты написаны заново. Подробности — analysis/CODE_RECOVERY.md. Историческая первая сборка является материалом восстановления; для работы запускайте только windows-1.0.0.

Рабочие конфигурации с секретами, личная БД, Maven target и промежуточные рендеры не входят в передаваемые исходники. Старые оригинальные DOCX сохранены без редактирования. В Git не включены секреты, личные данные БД и исходные документы.
