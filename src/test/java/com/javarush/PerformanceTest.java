package com.javarush;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.javarush.DAO.CityDAO;
import com.javarush.DAO.CountryDAO;
import com.javarush.domain.City;
import com.javarush.domain.Country;
import com.javarush.domain.CountryLanguage;
import com.javarush.redis.CityCountry;
import com.javarush.redis.Language;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisFuture;
import io.lettuce.core.RedisURI;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.async.RedisAsyncCommands;
import io.lettuce.core.api.sync.RedisStringCommands;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.hibernate.cfg.Environment;
import org.junit.jupiter.api.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.Objects.nonNull;
import static org.junit.jupiter.api.Assertions.*;

class PerformanceTest {

    private static SessionFactory sessionFactory;
    private static RedisClient redisClient;

    private static ObjectMapper mapper;

    private static CityDAO cityDAO;
    private static CountryDAO countryDAO;

    List<Integer> testIds = List.of(3, 2545, 123, 4, 189, 89, 3458, 1189, 10, 102);


    @BeforeAll
    static void setUp() {
        sessionFactory = prepareRelationalDb();
        cityDAO = new CityDAO(sessionFactory);
        countryDAO = new CountryDAO(sessionFactory);

        redisClient = prepareRedisClient();

        mapper = new ObjectMapper();

        List<City> allCities = fetchData();
        List<CityCountry> preparedData = transformData(allCities);
        pushToRedis(preparedData);
    }

    @AfterAll
    static void tearDown() {
        if (nonNull(sessionFactory)) {
            sessionFactory.close();
        }

        if (nonNull(redisClient)) {
            redisClient.shutdown();
        }
    }

    @Test
    void testRedisPerformance() {
        long startRedis = System.currentTimeMillis();
        try (StatefulRedisConnection<String, String> connection = redisClient.connect()) {
            RedisStringCommands<String, String> sync = connection.sync();
            for (Integer id: testIds) {
                String value = sync.get(String.valueOf(id));
                assertNotNull(value, "Данные для города " + id + " не найдены в Redis.");
                try {
                    mapper.readValue(value, CityCountry.class);
                } catch (JsonProcessingException e) {
                    e.printStackTrace();
                }
            }
        }
        long stopRedis = System.currentTimeMillis();
        System.out.printf("%s:\t%d ms\n", "Redis", (stopRedis - startRedis));
    }

    @Test
    void testMysqlPerformance() {
        long startMysql = System.currentTimeMillis();
        try (Session session = sessionFactory.getCurrentSession()) {
            session.beginTransaction();
            for (Integer id : testIds) {
                City city = cityDAO.getById(id);
 //               Set<CountryLanguage> languages = city.getCountry().getLanguages();
                assertNotNull(city, "Город с id " + id + " не найден в MySQL.");
            }
            session.getTransaction().commit();
        }
        long stopMysql = System.currentTimeMillis();

        System.out.printf("%s:\t%d ms\n", "MySQL", (stopMysql - startMysql));
    }

    private static SessionFactory prepareRelationalDb() {
        Properties properties = new Properties();
        properties.put(Environment.DIALECT, "org.hibernate.dialect.MySQL8Dialect");
        properties.put(Environment.DRIVER, "com.p6spy.engine.spy.P6SpyDriver");
        properties.put(Environment.URL, "jdbc:p6spy:mysql://localhost:3307/world");
        properties.put(Environment.USER, "root");
        properties.put(Environment.PASS, "root");
        properties.put(Environment.CURRENT_SESSION_CONTEXT_CLASS, "thread");
        properties.put(Environment.HBM2DDL_AUTO, "validate");
        properties.put(Environment.STATEMENT_BATCH_SIZE, "100");

        sessionFactory = new Configuration()
                .addAnnotatedClass(Country.class)
                .addAnnotatedClass(City.class)
                .addAnnotatedClass(CountryLanguage.class)
                .addProperties(properties)
                .buildSessionFactory();
        return sessionFactory;
    }

    private static RedisClient prepareRedisClient() {
        RedisClient redisClient = RedisClient.create(RedisURI.create("localhost", 6379));
        try (StatefulRedisConnection<String, String> connection = redisClient.connect()) {
            System.out.println("\nConnected to Redis\n");
        }
        return redisClient;
    }

    private static List<City> fetchData() {
        try (Session session = sessionFactory.getCurrentSession()) {
            List<City> allCities = new ArrayList<>();
            session.beginTransaction();

            allCities.addAll(cityDAO.getAll());

            session.getTransaction().commit();
            return allCities;
        }
    }

    // Отдельный запрос для каждого города.
    // Медленная запись. Не порядок.
    // sync.set(String.valueOf(cityCountry.getId()), mapper.writeValueAsString(cityCountry));
    // Попробуем через connection.async()

    private static void pushToRedis(List<CityCountry> data) {
        try (StatefulRedisConnection<String, String> connection = redisClient.connect()) {
            RedisAsyncCommands<String, String> async = connection.async();
            // Отключаем автомотическое выполнение комманд
            async.setAutoFlushCommands(false);

            List<RedisFuture> futures = new ArrayList<>();
            for (CityCountry cityCountry : data) {
                String json = mapper.writeValueAsString(cityCountry);
                futures.add(async.set(String.valueOf(cityCountry.getId()), json));
            }

            async.flushCommands();
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    private static List<CityCountry> transformData(List<City> cities) {
        return cities.stream().map(city -> {
            CityCountry res = new CityCountry();
            res.setId(city.getId());
            res.setName(city.getName());
            res.setDistrict(city.getDistrict());
            res.setPopulation(city.getPopulation());

            Country country = city.getCountry();
            res.setCountryCode(country.getCode());
            res.setAlternativeCountryCode(country.getAlternativeCode());
            res.setCountryName(country.getName());
            res.setContinent(country.getContinent());
            res.setCountryRegion(country.getRegion());
            res.setCountrySurfaceArea(country.getSurfaceArea());
            res.setCountryPopulation(country.getPopulation());
            Set<CountryLanguage> countryLanguage = country.getLanguages();
            Set<Language> languages = countryLanguage.stream().map(cl -> {
                Language language = new Language();
                language.setLanguage(cl.getLanguage());
                language.setIsOfficial(cl.getIsOfficial());
                language.setPercentage(cl.getPercentage());
                return language;
            }).collect(Collectors.toSet());
            res.setLanguages(languages);

            return res;
        }).collect(Collectors.toList());
    }
}