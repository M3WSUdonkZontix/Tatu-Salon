# Анализ двух отчётов Анны за второй курс

Дата анализа: 01.12.2026. Источники сохранены без изменений в original_reports/year_2. Номера абзацев ниже относятся к порядку XML-абзацев документа, включая ячейки таблиц; это не номера страниц Word.

## Подтверждённое назначение и технологии

В обоих документах описана «Информационная система тату-салона», а не карта. OtchetOAP (1).docx, абзацы 318–359, 833–911: запись клиента к мастеру, услуги, портфолио, отзывы, административные справочники. OtchetBDlos.docx, абзацы 395–407: та же предметная область и семь основных сущностей.

В тексте указаны Java 17, JavaFX 21, JDBC, Maven, Git, IntelliJ IDEA, Microsoft SQL Server 2018/2022; в FXML стоит пространство имён JavaFX 21. Файлов pom.xml и db.properties не приложено, поэтому точные версии драйвера, зависимостей и параметры исходной сборки неизвестны. Наличие Spring Boot, HTTP API и PostgreSQL в исходном приложении не подтверждено.

Архитектура: JavaFX/FXML/CSS, контроллеры, POJO-модели, глобальный MainApp.dbManager, один DatabaseManager с JDBC Connection, статический Session. Клиент напрямую обращается к SQL Server. Самостоятельная серверная часть в листингах не найдена. Изображения эскизов хранятся в VARBINARY(MAX), а не как внешние пути к рабочему столу.

## Пользовательские сценарии и формы

- Клиент: регистрация, вход, выбор мастера, услуги, даты и свободного времени; список собственных записей и отмена; просмотр портфолио и увеличение картинки; отзыв после завершённого посещения.
- Мастер: собственное расписание, завершение записи, удаление выполненных/отменённых записей, загрузка и удаление своих эскизов.
- Администратор: добавление, изменение и удаление мастеров и услуг с проверкой связанных записей.
- Вход: логин и пароль. Регистрация: ФИО, телефон, email, логин, пароль. Мастер: ФИО, специализация, стаж, телефон. Услуга: название, цена, сложность, длительность. Отзыв: мастер, оценка 1–5, комментарий. Эскиз: название и файл изображения.

Сохранение заявлено через SQL-таблицы. Подтверждение фактической работы старой версии ограничено содержимым предоставленных отчётов и встроенными снимками; исходный исполняемый проект и резервная копия БД не предоставлены. Старые надписи «Успешно» не считаются результатом текущего тестирования.

## Найденные классы

| Класс | Состояние листинга | Основной источник |
|---|---|---|
| com.tattoosalon.MainApp | Полный текст, но зависит от отсутствующих компонентов | OAP, абзац 960 |
| controllers.AdminMastersController | Оборван диалог, отсутствует значительная часть методов | 962 |
| controllers.AdminServicesController | Оборван внутри редактирования | 963 |
| controllers.RegisterController | Только хвост без объявления класса | 964 |
| controllers.ReviewsController | Потеряны границы методов и объявления переменных | 965 |
| db.DatabaseManager | Оборван внутри строки/метода registerClient | 967 |
| models.Appointment | Полный | 970 |
| models.Client | Полный | 971 |
| models.Master | Полный | 972 |
| utils.Session | Полный | 974 |

Всего 9 явных объявлений Java-классов и отдельный хвост RegisterController. Упомянуты, но не предоставлены полными листингами: LoginController, RegisterController, AppointmentController, AppointmentsController, MainController, MasterAppointmentsController, PortfolioController, SketchesController, модели Service, Review, Sketch, User. Дерево проекта на встроенном изображении OAP image2.png подтверждает имена файлов, но не заменяет их исходники.

## Методы и ресурсы

MainApp: start, main. Session: getCurrentUser, setCurrentUser, isLoggedIn, logout.

DatabaseManager содержит доступный текст конструктора, buildUrl, connect, isConnected, close, authenticate, начало registerClient. По описаниям также требуются getAllMasters, addMaster, updateMaster, deleteMaster, getAllServices, addService, updateService, deleteService, createAppointment, getAppointmentsByClient, cancelAppointment, getBookedTimeSlots, getAppointmentsByMaster, updateAppointmentStatus, deleteAppointment, getSketchesByMaster, addSketch, deleteSketch, addReview, getReviewsByMaster, hasCompletedAppointment. Для этих методов нельзя утверждать наличие полного исходного текста.

AdminMastersController: initialize, refresh, showAddDialog, editMaster, deleteMaster, хвост showMasterDialog и showAlert. AdminServicesController: initialize, refresh, showAddDialog, editService, упоминания showServiceDialog/deleteService. ReviewsController: initialize и showAlert; тело добавления отзыва смешано с initialize. У хвоста регистрации виден handleGoToLogin. Отдельные фрагменты содержат bookAppointment, setCellFactory/updateItem и проверки статуса перед удалением.

У Appointment найдены конструктор, геттеры/сеттеры id/clientId/masterId/serviceId/appointmentTime/status/finalPrice/masterName/serviceName/clientName, getFormattedTime, getLocalizedStatus. У Client — конструктор и пары get/set для id, fullName, phone, email, registrationDate. У Master — конструктор и get/set для id, fullName, specialization, experience, phone, portfolioUrl. Машинный перечень методов по каждому извлечённому фрагменту находится в document_fragments/manifest.json.

Полностью доступны FXML admin_masters_view, admin_services_view, appointments_view и login; следующий FXML обрывается после импортов. CSS извлечён целиком: тёмно-серые панели, красный акцент, Segoe UI/Roboto, таблицы и вкладки. Изображений в старом OAP — 17 файлов, в старом отчёте БД — 41. Они просмотрены как иллюстрации источников, а не переиспользованы как доказательства новой реализации.

## Структура БД

Семь основных таблиц: Client, Master, Service, Appointment, Review, Sketch, Users. Ключи и поля доступны в OtchetBDlos.docx, абзацы 438–510. В дальнейшем описана AppointmentDeleteLog; запрос к Category и Service.category_id присутствует, но определения этих объектов в схеме нет.

Найдены SELECT/INSERT/UPDATE, вычисления SUM, сортировка, LIKE/NOT LIKE, INNER/LEFT/RIGHT/FULL JOIN, представления v_ActiveAppointments/v_MasterRating/v_ServiceStats/v_ClientAppointments, процедуры sp_CreateAppointment/sp_GetClientAppointments, триггеры запрета удаления мастера и аудита удаления записи, примеры создания ролей, BACKUP/RESTORE. Это T-SQL. Автоматически выполнять скрипты администрирования из отчёта нельзя: они создают общие логины и содержат чужие абсолютные пути и демонстрационные пароли.

## Обнаруженные проблемы

1. Четыре прикладных листинга повреждены/оборваны, часть контроллеров, моделей, FXML и конфигурация отсутствуют. Исходная версия в таком виде не компилируется.
2. Пароли в старом описании хранятся открыто, а DatabaseManager содержит запасные учётные данные. Их не перенесено в активный код; исходные фрагменты исключены из Git.
3. UI обращается к одной JDBC Connection; блокирование интерфейса и безопасность нельзя считать решёнными наличием тайм-аута подключения.
4. UNIQUE(master_id, appointment_time, status) разрешает разные активные статусы в одно время и ограничивает повторные отмены; длительность услуги не учитывается при пересечении сеансов.
5. createAppointment и описание расчёта цены различаются: фрагмент клиента использует базовую цену, процедура применяет коэффициент. Правило нужно централизовать на сервере.
6. В SQL отсутствует объявленная в одном JOIN таблица Category. v_ActiveAppointments фактически фильтрует будущие записи, а не текущую неделю.
7. USER_ID() обозначает пользователя SQL Server, а не Client.id; фильтрация личных данных этим сравнением некорректна. Полномочия необходимо проверять на сервере по аутентификации.
8. Ссылка https://github.com/annalosevskaya/tattoo-salon-app возвращает 404 через подключённый GitHub. Это означает недоступность для текущего подключения, а не доказательство отсутствия репозитория.
9. Старое содержание имеет ошибочные страницы и пропуски; отдельные формулировки и объёмы часов внутри бланков противоречат друг другу. Новые отчёты нельзя получить простой заменой фамилии.

## Граница восстановления

Достоверно восстановлены доступные полные модели Appointment, Client, Master и Session, исходный CSS и частично адаптированное окно входа. User написан заново по полям схемы и месту вызова конструктора; пароль в объекте пользователя не хранится. MainApp адаптирован для запуска без отсутствующей БД. Авторизация и регистрация в окне отключены с явным сообщением о состоянии. Это частичное восстановление, а не готовая система тату-салона.

Не найдены файлы исходного Git-проекта, Maven POM, db.properties, полный набор контроллеров/FXML и файл исходной БД. Полное восстановление бизнес-функций потребует нового кода с отдельным описанием происхождения. Заявленные в отчётах старые функции должны быть перепроверены после их реализации.
