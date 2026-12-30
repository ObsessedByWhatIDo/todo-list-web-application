# Todo List Web Application

Учебный проект: веб-приложение «Планировщик дел» на Spring MVC и Hibernate, данные хранятся в PostgreSQL. Создаётся по урокам курса Code Kitchen по Spring.

**Статус:** блоки Spring MVC (уроки 7–10) и Hibernate (уроки 11–20) завершены. Практика по Hibernate, уроки 12–18, лежит в отдельном проекте: [hibernate-example](https://github.com/ObsessedByWhatIDo/hibernate-example).

## Стек

- Java
- Maven (web-архетип, упаковка WAR)
- Spring MVC, Spring ORM
- Hibernate ORM 7 (JPA)
- PostgreSQL 18 в Docker
- Apache Commons DBCP2 (пул соединений)
- Servlet API
- Apache Tomcat (запуск через плагин Smart Tomcat в IntelliJ IDEA)
- JSP + JSTL (страницы-представления)

## Что уже реализовано

- Конфигурация на Java-коде, без `web.xml`: `WebConfig` (`@Configuration`, `@ComponentScan`, `@EnableWebMvc`, `ViewResolver`, обработчик статики `/resources/**`) и `ApplicationInitializer` (регистрирует `DispatcherServlet` на `/`).
- Слои Controller → Service → DAO. `RecordDao` работает с PostgreSQL через Hibernate, задачи сохраняются после перезапуска приложения.
- Подключение к базе: `DatabaseConfig` (бины `DataSource` с пулом соединений, `EntityManagerFactory` и `JpaTransactionManager`), настройки в `application.properties`. Таблицу `records` Hibernate создаёт сам.
- Транзакциями управляет Spring: `@Transactional` на `RecordService`.
- Главная страница на JSP + JSTL: список задач, статистика (сколько активных и выполненных), сообщения для пустого списка.
- Добавление, выполнение и удаление задач через POST-формы с `redirect:/home`.
- Фильтр All / Active / Done через параметр `?filter=` (регистр не важен, при неверном значении показываются все задачи). При выполнении и удалении задачи фильтр сохраняется.
- Защита от XSS: пользовательский текст выводится через `<c:out>` и `fn:escapeXml`.
- Кириллица в формах: `CharacterEncodingFilter` (UTF-8) в `ApplicationInitializer`.

## Структура проекта

```
src/main/java/kz/mortcode/config      — WebConfig, DatabaseConfig, ApplicationInitializer
src/main/java/kz/mortcode/controller  — CommonController
src/main/java/kz/mortcode/service     — RecordService
src/main/java/kz/mortcode/dao         — RecordDao
src/main/java/kz/mortcode/entity      — Record, RecordStatus
src/main/java/kz/mortcode/dto         — RecordsContainerDto
src/main/resources                    — application.properties
src/main/webapp/WEB-INF/views         — main-page.jsp
src/main/webapp/resources/css         — main-page.css
```

## Как запустить

1. Склонировать репозиторий и открыть его в IntelliJ IDEA.
2. Дождаться загрузки Maven-зависимостей.
3. Поднять базу в Docker:

   ```
   docker run --name postgres-db2 -p 127.0.0.1:5432:5432 -v postgres-db2:/var/lib/postgresql -e POSTGRES_USER=mortician -e POSTGRES_PASSWORD=4321 -e POSTGRES_DB=hibernate_db -d postgres:18
   ```

4. Создать файл `src/main/resources/application.properties` (в репозитории его нет):

   ```
   db.driver=org.postgresql.Driver
   db.url=jdbc:postgresql://localhost:5432/hibernate_db
   db.username=mortician
   db.password=4321
   db.connection-pool.initial-size=2
   db.connection-pool.min-idle=2
   db.connection-pool.max-idle=8
   db.connection-pool.max-total=8
   hibernate.show_sql=true
   hibernate.hbm2ddl.auto=update
   ```

5. Создать конфигурацию запуска Smart Tomcat: указать папку установленного Tomcat и порт `8080`.
6. Запустить приложение и открыть в браузере `http://localhost:8080/home`.

## Как это работает

Запрос принимает Tomcat и передаёт его в `DispatcherServlet` (Front Controller). Тот находит метод контроллера по `@RequestMapping`, контроллер вызывает сервис, а сервис — DAO. Перед методом сервиса Spring открывает транзакцию, DAO обращается к базе через `EntityManager`, и Hibernate превращает вызовы в SQL-запросы к PostgreSQL. `GET /home` кладёт в `Model` записи и статистику и возвращает `main-page`. `ViewResolver` собирает путь к JSP, и JSTL отрисовывает страницу на сервере. POST-запросы (`/add-record`, `/make-record-done`, `/delete-record`) меняют данные и отвечают `redirect:/home`.

## Заметки по урокам

### Урок 8
- Статические ресурсы: `addResourceHandler("/resources/**")` в WebConfig, без него 404 на CSS
- Слои Controller → Service → DAO. `@Service` и `@Repository` это `@Component` с меткой
- DAO отдаёт копию списка, но поверхностную: `setStatus` меняет оригинал
- `Model` → `${ключ}` в JSP подставляется на сервере при каждом запросе

### Урок 9
- JSTL: `<c:forEach items="${records}" var="record">`, `<c:if test>`, `<c:choose>` с `<c:when>` и `<c:otherwise>`. Нужны зависимость в pom.xml и `taglib` в начале JSP
- `@RequestParam` связывает query-параметр или поле формы с аргументом метода. Имена совпадают, иначе `name = "..."`
- Формы, меняющие состояние, отправляем POST. Какую запись менять, передаём через `<input type="hidden" name="id">`
- Записи идентифицируем по уникальному `id`, а не по `title`: дубликаты ломали и «выполнить», и «удалить»
- Post/Redirect/Get: после POST отвечаем `redirect:/home` (302 + Location), браузер делает новый GET. F5 повторяет уже GET, а не POST, поэтому дубликатов нет. Отрисовка страницы остаётся в одном методе
- `counterSequence++` и `ArrayList` не потокобезопасны. Singleton-бины в Spring общие для всех потоков Tomcat, лечится `AtomicInteger` и потокобезопасными коллекциями

### Урок 10
- DTO хранит только данные для страницы (`RecordsContainerDto`: записи + статистика), entity повторяет структуру хранилища. Лежат в разных пакетах: `dto` и `entity`
- CharacterEncodingFilter: сервлет-фильтр, который ставит UTF-8 до чтения параметров. Без него кириллица из POST-форм ломается
- `Model` (Spring): поднос атрибутов для JSP на один запрос, Spring передаёт его в метод сам. Это не БД, а способ передать данные модели во View
- `${...}` в JSP не экранирует HTML, это путь к XSS. Пользовательский текст выводим через `<c:out>` или `fn:escapeXml`

### Урок 19
- `DatabaseConfig` помечен `@Configuration`, поэтому `@ComponentScan` находит его сам. В `setPackagesToScan` указываем пакет с entity, иначе Hibernate не увидит `Record`
- `EntityManagerFactory` один на приложение, потокобезопасен, внедряется в DAO через конструктор. `EntityManager` не потокобезопасен: создаём в каждом методе и закрываем в `finally`
- Параметры в HQL: `WHERE id = :id` и `setParameter("id", id)`. Значения не приклеиваем к строке, иначе возможна инъекция
- `id` теперь генерирует база (`IDENTITY`) вместо `counterSequence`. Поля entity без `final`, нужен конструктор без параметров

### Урок 20
- `@PersistenceContext` кладёт в поле прокси `EntityManager`: у каждой транзакции он свой, открывать и закрывать вручную не нужно
- `@Transactional` (из `org.springframework`): перед методом открывается транзакция, после него `commit`, при `RuntimeException` и `Error` — `rollback`. Нужны `@EnableTransactionManagement` и бин `JpaTransactionManager`
- `@Transactional` ставим на сервис: один метод бизнес-логики — одна транзакция. Для чтения `@Transactional(readOnly = true)`
- Connection pool держит открытые соединения и выдаёт их повторно, а не открывает новое на каждый запрос. Настраивается в `DataSource` (`BasicDataSource`)
- Без `ORDER BY` порядок строк из базы не гарантирован, после `UPDATE` задачи прыгали по списку
