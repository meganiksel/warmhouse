# Project_template

Это шаблон для решения проектной работы. Структура этого файла повторяет структуру заданий.

# Задание 1. Анализ и планирование

### 1. Описание функциональности монолитного приложения

**Управление отоплением:**

- Пользователи могут удалённо включать и выключать отопление в своих домах через веб-интерфейс
- Система поддерживает создание, обновление и удаление датчиков отопления (полный CRUD)
- Система позволяет обновлять текущее значение и статус датчиков (active/inactive)
- Каждая установка сопровождается выездом специалиста для подключения системы отопления

**Мониторинг температуры:**

- Пользователи могут просматривать текущую температуру в своих домах через веб-интерфейс
- Система получает данные о температуре с удалённых датчиков через внешний сервис (temperature-api)
- Поддерживается мониторинг температуры по локациям (Living Room, Bedroom, Kitchen)
- При запросе списка датчиков данные о температуре обогащаются в реальном времени из внешнего API

### 2. Анализ архитектуры монолитного приложения

| Характеристика | Описание |
|---|---|
| Язык программирования | Go 1.22 |
| Веб-фреймворк | Gin v1.8.2 |
| База данных | PostgreSQL 16 |
| Драйвер БД | pgx/v5 (пул соединений через pgxpool) |
| Архитектура | Монолитная, трёхслойная: handlers → services → db |
| Схема БД | Единственная таблица `sensors` |
| Взаимодействие | Полностью синхронное (HTTP-запросы) |
| Внешние зависимости | temperature-api — внешний сервис для получения данных температуры |
| Развёртывание | Docker-контейнер, требует полной пересборки и перезапуска |
| Масштабируемость | Ограничена — монолит нельзя масштабировать по частям |
| Количество клиентов | ~100 веб-клиентов, ~100 модулей управления отоплением |

### 3. Определение доменов и границы контекстов

**Домены As-Is (текущая система):**

1. **Управление датчиками (Sensor Management)** — CRUD-операции с датчиками, хранение метаданных (название, тип, локация, единицы измерения, статус). Границы: таблица `sensors`, endpoints `/api/v1/sensors/*`.
2. **Мониторинг температуры (Temperature Monitoring)** — получение и отображение данных температуры с внешнего API, обогащение данных датчиков в реальном времени. Границы: сервис `TemperatureService`, endpoint `/api/v1/sensors/temperature/:location`.

**Домены To-Be (целевая экосистема «Тёплый дом»):**

1. **Управление пользователями (User Management)** — регистрация, аутентификация, профили, управление доступом к домам. SaaS самообслуживание.
2. **Управление домами (House Management)** — дома, комнаты, привязка модулей и устройств к домам.
3. **Управление устройствами (Device Management)** — реестр устройств, типы устройств, отправка команд, отслеживание статусов. Поддержка подключения партнёрских устройств по стандартным протоколам.
4. **Телеметрия (Telemetry)** — асинхронный сбор, хранение и аналитика показаний с датчиков и устройств.
5. **Управление отоплением (Heating Control)** — включение/выключение, настройка температуры.
6. **Управление освещением (Lighting Control)** — управление светом.
7. **Управление воротами (Gate Control)** — открытие/закрытие автоматических ворот.
8. **Видеонаблюдение (Surveillance)** — удалённый просмотр камер наблюдения.
9. **Движок сценариев (Scenario Engine)** — пользовательская автоматизация и программирование поведения модулей.

### 4. Проблемы монолитного решения

- **Тесная связанность компонентов** — изменение логики одного модуля (например, мониторинга) может затронуть другие (управление датчиками), так как весь код находится в одной кодовой базе.
- **Единая точка отказа** — сбой монолита полностью останавливает всю систему, включая все функции.
- **Ограниченная масштабируемость** — невозможно масштабировать отдельные «горячие» компоненты (например, телеметрию) независимо от остальных.
- **Bottleneck на уровне БД** — единственная таблица `sensors` для всей бизнес-логики; при росте числа устройств и домов производительность упадёт.
- **Синхронная обработка** — все запросы обрабатываются последовательно, нет возможности асинхронной обработки телеметрии.
- **Сложность развёртывания** — любое обновление требует полного перезапуска всего приложения, что приводит к даунтайму.
- **Невозможность добавления новых типов устройств** без модификации ядра монолита (освещение, ворота, камеры).
- **Отсутствие самообслуживания** — пользователь не может самостоятельно подключить устройство, требуется выезд специалиста.
- **Сложность параллельной разработки** — команда из 5 разработчиков работает над одной кодовой базой, что создаёт конфликты и замедляет релизы.

### 5. Визуализация контекста системы — диаграмма С4

```plantuml
@startuml C4_Context
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Context.puml

LAYOUT_WITH_LEGEND()

title Диаграмма контекста системы «Тёплый дом» (As-Is)

Person(user, "Пользователь", "Владелец дома. Управляет отоплением и просматривает температуру через веб-интерфейс.")
Person(support, "Служба поддержки", "Обслуживает клиентов, помогает с подключением и настройкой системы.")
Person(installer, "Специалист по установке", "Выезжает к клиенту для подключения системы отопления.")

System(smartHome, "Smart Home System", "Монолитное Go-приложение. Управление датчиками отопления и мониторинг температуры.")

System_Ext(tempApi, "Temperature API", "Внешний сервис, предоставляющий данные о температуре с удалённых датчиков.")
SystemDb(postgres, "PostgreSQL", "Хранение данных о датчиках: метаданные, значения, статусы.")

Rel(user, smartHome, "Управление отоплением, просмотр температуры", "HTTPS")
Rel(support, smartHome, "Обслуживание клиентов", "HTTPS")
Rel(installer, smartHome, "Настройка датчиков", "HTTPS")
Rel(smartHome, tempApi, "Получение данных температуры", "HTTP/JSON")
Rel(smartHome, postgres, "Чтение и запись данных", "SQL/TCP")
@enduml
```

# Задание 2. Проектирование микросервисной архитектуры

**Диаграмма контейнеров (Containers)**

```plantuml
@startuml C4_Containers
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Container.puml

LAYOUT_WITH_LEGEND()

title Диаграмма контейнеров системы «Тёплый дом» (To-Be)

Person(user, "Пользователь", "Владелец дома. Управляет устройствами, просматривает телеметрию, настраивает сценарии.")

System_Boundary(warmhouse, "Экосистема «Тёплый дом»") {
    Container(apiGateway, "API Gateway", "Nginx / Traefik", "Единая точка входа. Маршрутизация запросов к микросервисам, аутентификация.")

    Container(sensorService, "Sensor Service", "Go / Gin", "Управление датчиками: CRUD, обновление значений и статусов. Существующий монолит.")
    Container(telemetryService, "Telemetry Service", "TypeScript / Express", "Сбор, хранение и предоставление телеметрии с устройств.")
    Container(deviceService, "Device Service", "Kotlin / Ktor", "Реестр устройств, типы, команды, управление статусами.")

    ContainerDb(sensorDb, "Sensor DB", "PostgreSQL", "Таблица sensors")
    ContainerDb(telemetryDb, "Telemetry DB", "PostgreSQL", "Таблица telemetry_data")
    ContainerDb(deviceDb, "Device DB", "PostgreSQL", "Таблицы devices, device_types")

    Container(messageBroker, "Message Broker", "RabbitMQ / Kafka", "Асинхронная доставка событий телеметрии и команд между сервисами.")
}

System_Ext(tempApi, "Temperature API", "Сервис-эмулятор данных температуры с датчиков.")

Rel(user, apiGateway, "REST API запросы", "HTTPS")
Rel(apiGateway, sensorService, "Маршрутизация /api/v1/sensors", "HTTP")
Rel(apiGateway, telemetryService, "Маршрутизация /api/v1/telemetry", "HTTP")
Rel(apiGateway, deviceService, "Маршрутизация /api/v1/devices", "HTTP")

Rel(sensorService, sensorDb, "Чтение/запись", "SQL")
Rel(sensorService, tempApi, "Получение температуры", "HTTP/JSON")
Rel(sensorService, messageBroker, "Публикация событий датчиков", "AMQP")

Rel(telemetryService, telemetryDb, "Чтение/запись", "SQL")
Rel(telemetryService, messageBroker, "Подписка на события телеметрии", "AMQP")

Rel(deviceService, deviceDb, "Чтение/запись", "SQL")
Rel(deviceService, messageBroker, "Публикация/подписка команд", "AMQP")
@enduml
```

**Диаграмма компонентов (Components) — Sensor Service (Go)**

```plantuml
@startuml C4_Components_SensorService
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Component.puml

LAYOUT_WITH_LEGEND()

title Компоненты Sensor Service (Go)

Container_Boundary(sensorService, "Sensor Service") {
    Component(sensorHandlers, "Sensor Handlers", "Go / Gin", "HTTP-обработчики: CRUD датчиков, обновление значений.")
    Component(tempService, "Temperature Service", "Go / net/http", "HTTP-клиент для получения данных температуры из Temperature API.")
    Component(sensorRepo, "Sensor Repository", "Go / pgx", "Слой доступа к данным: SQL-запросы к таблице sensors.")
    Component(sensorModels, "Sensor Models", "Go structs", "Модели данных: Sensor, SensorCreate, SensorUpdate.")
}

ContainerDb(sensorDb, "Sensor DB", "PostgreSQL", "Таблица sensors")
System_Ext(tempApi, "Temperature API", "Внешний сервис данных температуры")

Rel(sensorHandlers, tempService, "Запрос температуры для обогащения данных")
Rel(sensorHandlers, sensorRepo, "CRUD операции")
Rel(sensorHandlers, sensorModels, "Использует модели")
Rel(sensorRepo, sensorDb, "SQL запросы", "pgx/v5")
Rel(tempService, tempApi, "GET /temperature", "HTTP/JSON")
@enduml
```

**Диаграмма компонентов (Components) — Telemetry Service (TypeScript)**

```plantuml
@startuml C4_Components_TelemetryService
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Component.puml

LAYOUT_WITH_LEGEND()

title Компоненты Telemetry Service (TypeScript)

Container_Boundary(telemetryService, "Telemetry Service") {
    Component(telemetryRoutes, "Telemetry Routes", "Express Router", "HTTP-обработчики: приём и выдача телеметрии.")
    Component(telemetryLogic, "Telemetry Logic", "TypeScript", "Бизнес-логика: валидация, агрегация данных.")
    Component(telemetryRepo, "Telemetry Repository", "pg (node-postgres)", "Слой доступа к данным: SQL-запросы к таблице telemetry_data.")
    Component(telemetryModels, "Telemetry Models", "TypeScript interfaces", "Интерфейсы данных: TelemetryRecord, TelemetryCreate.")
}

ContainerDb(telemetryDb, "Telemetry DB", "PostgreSQL", "Таблица telemetry_data")

Rel(telemetryRoutes, telemetryLogic, "Вызов бизнес-логики")
Rel(telemetryLogic, telemetryRepo, "CRUD операции")
Rel(telemetryLogic, telemetryModels, "Использует интерфейсы")
Rel(telemetryRepo, telemetryDb, "SQL запросы", "pg")
@enduml
```

**Диаграмма компонентов (Components) — Device Service (Kotlin)**

```plantuml
@startuml C4_Components_DeviceService
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Component.puml

LAYOUT_WITH_LEGEND()

title Компоненты Device Service (Kotlin)

Container_Boundary(deviceService, "Device Service") {
    Component(deviceRoutes, "Device Routes", "Ktor Routing", "HTTP-обработчики: CRUD устройств, отправка команд.")
    Component(deviceLogic, "Device Logic", "Kotlin", "Бизнес-логика: валидация, обработка команд, управление статусами.")
    Component(deviceRepo, "Device Repository", "Exposed ORM", "Слой доступа к данным: таблицы devices и device_types.")
    Component(deviceModels, "Device Models", "Kotlin data classes", "Модели данных: Device, DeviceType, DeviceCommand.")
}

ContainerDb(deviceDb, "Device DB", "PostgreSQL", "Таблицы devices, device_types")

Rel(deviceRoutes, deviceLogic, "Вызов бизнес-логики")
Rel(deviceLogic, deviceRepo, "CRUD операции")
Rel(deviceLogic, deviceModels, "Использует модели")
Rel(deviceRepo, deviceDb, "SQL запросы", "Exposed/JDBC")
@enduml
```

**Диаграмма кода (Code) — Device Service**

```plantuml
@startuml Code_DeviceService
title Диаграмма классов — Device Service (Kotlin)

class Device {
    +id: Long
    +name: String
    +typeId: Long
    +houseId: Long
    +serialNumber: String
    +status: DeviceStatus
    +location: String
    +lastUpdated: Instant
    +createdAt: Instant
}

class DeviceType {
    +id: Long
    +name: String
    +description: String
    +protocol: String
}

enum DeviceStatus {
    ONLINE
    OFFLINE
    ERROR
}

class DeviceCommand {
    +deviceId: Long
    +command: String
    +parameters: Map<String, Any>
    +timestamp: Instant
}

class DeviceRoutes {
    +registerRoutes(routing: Routing): void
    +getAllDevices(call: ApplicationCall): void
    +getDeviceById(call: ApplicationCall): void
    +createDevice(call: ApplicationCall): void
    +updateDevice(call: ApplicationCall): void
    +sendCommand(call: ApplicationCall): void
}

class DeviceService {
    -repository: DeviceRepository
    +getAll(): List<Device>
    +getById(id: Long): Device?
    +create(device: Device): Device
    +update(id: Long, device: Device): Device
    +sendCommand(cmd: DeviceCommand): CommandResult
}

class DeviceRepository {
    +findAll(): List<Device>
    +findById(id: Long): Device?
    +insert(device: Device): Device
    +update(id: Long, device: Device): Device
    +delete(id: Long): Boolean
}

DeviceRoutes --> DeviceService : uses
DeviceService --> DeviceRepository : uses
DeviceRepository --> Device : manages
Device --> DeviceType : has type
Device --> DeviceStatus : has status
DeviceService --> DeviceCommand : processes
@enduml
```

# Задание 3. Разработка ER-диаграммы

```plantuml
@startuml ER_Diagram
title ER-диаграмма экосистемы «Тёплый дом»

entity "User" as user {
    * id : SERIAL <<PK>>
    --
    * name : VARCHAR(100)
    * email : VARCHAR(255) <<UNIQUE>>
    * password_hash : VARCHAR(255)
    * created_at : TIMESTAMP
}

entity "House" as house {
    * id : SERIAL <<PK>>
    --
    * user_id : INT <<FK>>
    * name : VARCHAR(100)
    * address : VARCHAR(255)
    * created_at : TIMESTAMP
}

entity "DeviceType" as device_type {
    * id : SERIAL <<PK>>
    --
    * name : VARCHAR(100)
    * description : TEXT
    * protocol : VARCHAR(50)
}

entity "Device" as device {
    * id : SERIAL <<PK>>
    --
    * type_id : INT <<FK>>
    * house_id : INT <<FK>>
    * serial_number : VARCHAR(100) <<UNIQUE>>
    * name : VARCHAR(100)
    * status : VARCHAR(20)
    * location : VARCHAR(100)
    * last_updated : TIMESTAMP
    * created_at : TIMESTAMP
}

entity "Module" as module {
    * id : SERIAL <<PK>>
    --
    * house_id : INT <<FK>>
    * name : VARCHAR(100)
    * type : VARCHAR(50)
    * config : JSONB
    * status : VARCHAR(20)
    * created_at : TIMESTAMP
}

entity "TelemetryData" as telemetry {
    * id : SERIAL <<PK>>
    --
    * device_id : INT <<FK>>
    * value : FLOAT
    * unit : VARCHAR(20)
    * timestamp : TIMESTAMP
}

entity "Sensor" as sensor {
    * id : SERIAL <<PK>>
    --
    * name : VARCHAR(100)
    * type : VARCHAR(50)
    * location : VARCHAR(100)
    * value : FLOAT
    * unit : VARCHAR(20)
    * status : VARCHAR(20)
    * last_updated : TIMESTAMP
    * created_at : TIMESTAMP
}

user ||--o{ house : "владеет"
house ||--o{ device : "содержит"
house ||--o{ module : "имеет"
device_type ||--o{ device : "определяет тип"
device ||--o{ telemetry : "генерирует"
@enduml
```

# Задание 4. Создание и документирование API

### 1. Тип API

Для взаимодействия микросервисов используется комбинация двух подходов:

1. **REST API (OpenAPI/Swagger)** — для синхронного взаимодействия между клиентом и микросервисами, а также для межсервисных запросов, требующих немедленного ответа (CRUD устройств, получение телеметрии, отправка команд).

2. **AsyncAPI** — для асинхронного взаимодействия через брокер сообщений (RabbitMQ). Используется для событий телеметрии (данные с датчиков публикуются в очередь и обрабатываются Telemetry Service) и для уведомлений об изменении статусов устройств.

**Обоснование:** REST API подходит для операций, где клиенту нужен немедленный ответ (получить список устройств, отправить команду). Асинхронное взаимодействие необходимо для потоковых данных телеметрии, которые генерируются датчиками с высокой частотой и не требуют немедленного ответа.

### 2. Документация API

Документация API размещена в директории `schemas/`:

- [Device Service API (OpenAPI)](schemas/device-api.yaml) — CRUD устройств и отправка команд
- [Telemetry Service API (OpenAPI)](schemas/telemetry-api.yaml) — приём и выдача данных телеметрии
- [Telemetry Events (AsyncAPI)](schemas/telemetry-events-asyncapi.yaml) — асинхронные события телеметрии через брокер сообщений

# Задание 5. Работа с docker и docker-compose

Перейдите в apps.

Там находится приложение-монолит для работы с датчиками температуры. В README.md описано как запустить решение.

Вам нужно:

1) сделать простое приложение temperature-api на любом удобном для вас языке программирования, которое при запросе /temperature?location= будет отдавать рандомное значение температуры.

Locations - название комнаты, sensorId - идентификатор названия комнаты

```
	// If no location is provided, use a default based on sensor ID
	if location == "" {
		switch sensorID {
		case "1":
			location = "Living Room"
		case "2":
			location = "Bedroom"
		case "3":
			location = "Kitchen"
		default:
			location = "Unknown"
		}
	}

	// If no sensor ID is provided, generate one based on location
	if sensorID == "" {
		switch location {
		case "Living Room":
			sensorID = "1"
		case "Bedroom":
			sensorID = "2"
		case "Kitchen":
			sensorID = "3"
		default:
			sensorID = "0"
		}
	}
```

2) Приложение следует упаковать в Docker и добавить в docker-compose. Порт по умолчанию должен быть 8081

3) Кроме того для smart_home приложения требуется база данных - добавьте в docker-compose файл настройки для запуска postgres с указанием скрипта инициализации ./smart_home/init.sql

Для проверки можно использовать Postman коллекцию smarthome-api.postman_collection.json и вызвать:

- Create Sensor
- Get All Sensors

Должно при каждом вызове отображаться разное значение температуры

Ревьюер будет проверять точно так же.


# **Задание 6. Разработка MVP**

Необходимо создать новые микросервисы и обеспечить их интеграции с существующим монолитом для плавного перехода к микросервисной архитектуре. 

### **Что нужно сделать**

1. Создайте новые микросервисы для управления телеметрией и устройствами (с простейшей логикой), которые будут интегрированы с существующим монолитным приложением. Каждый микросервис на своем ООП языке.
2. Обеспечьте взаимодействие между микросервисами и монолитом (при желании с помощью брокера сообщений), чтобы постепенно перенести функциональность из монолита в микросервисы. 

В результате у вас должны быть созданы Dockerfiles и docker-compose для запуска микросервисов. 
