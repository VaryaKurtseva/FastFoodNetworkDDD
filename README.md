

# FastFood Network

Единое веб-приложение ресторанной сети: **заказы посетителей**, **склад (FEFO)**, **закупки у поставщиков** и **аналитический отчёт**.

Реализовано с применением принципов **DDD**, **CQRS** и паттерна **Outbox**:
- командная сторона (PostgreSQL) — заказы, склад, закупки, outbox-события;
- Query-сторона (ClickHouse) — отчёт по выданным заказам;
- доставка событий из PostgreSQL в ClickHouse — через Outbox Relay с идемпотентной вставкой.


# Инструкция по запуску



# 1. Переходим в корень проекта: 
```powershell
cd "C:\Users\79262\OneDrive\Рабочий стол\миитик\7semestr\поп\FastFoodNetwork\ddd"
```
Все описанные ниже команды вводим в командную строку 

# 2. Открываем докер

```powershell
docker version
```

# 3. Запуск PostgreSQL

## 3.1. Запуск контейнера

Выбор необходимого сценария:

Вводим команду: 

```powershell
docker ps -a --filter name=fastfood-postgres
```

1. Если пусто, то нужен пункт 3.1.1.
2. Если вводится такая строчка: Status = UP, то ненужно ничего делать, все работает.
3. Если вводится такая строчка: Status = Exited / Created / Restarting, то нужен пункт 3.1.2.
4. Для проверки соотвествования параметров вводим: 
```powershell
docker inspect fastfood-postgres --format "{{.Config.Env}}"
```

Если вывод данной команды отличается от такого вывода: 
```
[POSTGRES_DB=fastfood POSTGRES_USER=fastfood POSTGRES_PASSWORD=fastfood ...]
```
, то нужен пункт 3.1.3.

### 3.1.1. Контейнера нет (первый запуск)

```powershell
docker run -d --name fastfood-postgres -e POSTGRES_DB=fastfood -e POSTGRES_USER=fastfood -e POSTGRES_PASSWORD=fastfood -p 5432:5432 postgres:16
```
### 3.1.2. Контейнер есть, но остановлен

```powershell
docker start fastfood-postgres
```

### 3.1.3. Контейнер есть, но с другими параметрами

```powershell
docker rm -f fastfood-postgres
docker run -d --name fastfood-postgres -e POSTGRES_DB=fastfood -e POSTGRES_USER=fastfood -e POSTGRES_PASSWORD=fastfood -p 5432:5432 postgres:16
```
## 3.2. Проверка запуска контейнера

```powershell
docker ps --filter name=fastfood-postgres
```
# 4. Запуск ClickHouse — сценарии по состоянию контейнера

## 4.1. Запуск контейнера в докере

Выбор необходимого сценария:

Вводим команду: 
```powershell
docker ps -a --filter name=fastfood-clickhouse
```

1. Если пусто, то нужен пункт 4.1.1.
2. Если вводится такая строчка: Status = UP, то ненужно ничего делать, все работает.
3. Если вводится такая строчка: Status = Exited / Created / Restarting, то нужен пункт 4.1.2.
4. Для проверки соотвествования параметров вводим:
```powershell
docker inspect fastfood-clickhouse --format "{{.Config.Env}}"
``` 
Если вывод данной команды отличается от такого вывода: `CLICKHOUSE_DB=default`, `CLICKHOUSE_USER=default`, `CLICKHOUSE_PASSWORD=`, то нужен пункт 4.1.3.

### 4.1.1 Контейнера нет (первый запуск)

```powershell
docker run -d --name fastfood-clickhouse -p 8123:8123 -p 9000:9000 -e CLICKHOUSE_DB=default -e CLICKHOUSE_USER=default -e CLICKHOUSE_PASSWORD= -e CLICKHOUSE_SKIP_USER_SETUP=1 clickhouse/clickhouse-server:24.3
```

###Инициализация таблицы

```powershell
Invoke-WebRequest -UseBasicParsing -Uri "http://localhost:8123/" -Method Post -Body "CREATE TABLE IF NOT EXISTS completed_orders_stats (order_id UInt64, completed_at DateTime, total_sum Decimal(18,2)) ENGINE = MergeTree() ORDER BY (completed_at, order_id)"
```

### 4.1.2. Контейнер есть, но остановлен

```powershell
docker start fastfood-clickhouse
```
### 4.1.3. Контейнер есть, но с другими параметрами

```powershell
docker rm -f fastfood-clickhouse
docker run -d --name fastfood-clickhouse -p 8123:8123 -p 9000:9000 -e CLICKHOUSE_DB=default -e CLICKHOUSE_USER=default -e CLICKHOUSE_PASSWORD= -e CLICKHOUSE_SKIP_USER_SETUP=1 clickhouse/clickhouse-server:24.3
```

###Инициализация таблицы

```powershell
Invoke-WebRequest -UseBasicParsing -Uri "http://localhost:8123/" -Method Post -Body "CREATE TABLE IF NOT EXISTS completed_orders_stats (order_id UInt64, completed_at DateTime, total_sum Decimal(18,2)) ENGINE = MergeTree() ORDER BY (completed_at, order_id)"
```

## 4.2. Проверка запуска контейнера

```powershell
curl.exe http://localhost:8123/ping
# Ok.
```

## 4.3. Проверка создания таблицы 

```powershell
curl.exe "http://localhost:8123/?query=SHOW+TABLES+FROM+default"
# completed_orders_stats
```
# 5. Запуск приложения

## 5.1. Первый запуск

```powershell
.\mvnw.cmd clean spring-boot:run
```
## 5.2. Быстрый повторный запуск

```powershell
.\mvnw.cmd spring-boot:run
```

# 6. Признаки успешного старта


В консоли должен появится баннер: 


```
============================================================
  FastFood Network — приложение запущено
============================================================
  Главная:            http://localhost:8088
  Заказы:             http://localhost:8088/orders
  Склад:              http://localhost:8088/inventory
  Закупки:            http://localhost:8088/purchasing
  Отчёт (ClickHouse): http://localhost:8088/reports/completed
------------------------------------------------------------
  PostgreSQL:  jdbc:postgresql://localhost:5432/fastfood
  ClickHouse:  jdbc:clickhouse://localhost:8123/default?compress=0
============================================================
```


# 7. Адреса веб-интерфейса:



Главная	http://localhost:8088/

Заказы	http://localhost:8088/orders

Склад	http://localhost:8088/inventory

Закупки	http://localhost:8088/purchasing

Отчёт	http://localhost:8088/reports/completed



