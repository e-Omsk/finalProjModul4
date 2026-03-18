# hibernate-mysql-redis

1. Задача (техническое требование)
```angular2html
- Оптимизация производительности с Hibernate и Redis
- Демо проект на базе БД MySql
- При просмотре детальной информации нужно отобразить:
    - города
    - страны
    - языки общения

- В реляционной БД хранятся в разных таблицах:
    - city – это таблица городов
    - country – таблица стран
    - country_language – таблица, в которой указывается какой процент населения в стране говорит на определенном языке

- Типичный запрос без опримизации может приводить к проблеме N + 1
```

2. Решение 
```angular2html
- Выгружаем агрегативные данные в Redis
- Приложение обращается к Redis и только при отсутствии данных к БД
- Структура данных:
    - 
    -
    -
    -
- Технологический стэк:
    - Java 23
    - Maven
    - Hibernate
    - MySql
    - Redis
    - P6Spy
    - Docker
- Domain:
    - city
    - country
    - country_language
- DAO - методы получения данных из MySql
- Redis DTO - клас  (плоская структура, готовая для кэша)
- Загружаем города из MySql, трансформируем в DTO, сохраняем в Redis, тестируем чтение 
```
3. Окружение
```bash
docker run --name mysql_JavaRush_module_4 -d -p 3307:3306 -e MYSQL_ROOT_PASSWORD=root --restart unless-stopped -v mysql:/var/lib/mysql mysql:8
docker run -d --name redis_JavaRush_module_4 -p 6379:6379 -p 8001:8001 redis/redis-stack:latest
```