package com.javarush.DAO;

import com.javarush.domain.City;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;

import java.util.List;

public class CityDAO {

    private final SessionFactory sessionFactory;

    public CityDAO(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public List<City> getAll() {
        Query<City> query = sessionFactory
                .getCurrentSession()
                .createQuery("SELECT DISTINCT c FROM City c " +
                        "JOIN FETCH c.country ct " +
                        "JOIN FETCH ct.languages", City.class);
        return query.list();
    }

    public int getTotalCount() {
        Query<Long> query = sessionFactory
                .getCurrentSession()
                .createQuery("SELECT COUNT(c) FROM City c", Long.class);
        return Math.toIntExact(query.uniqueResult());
    }

    public City getById(Integer id) {
        Query<City> query = sessionFactory
                .getCurrentSession()
  //              .createQuery("SELECT c FROM City c JOIN FETCH c.country WHERE c.id = :ID");
                .createQuery("SELECT c FROM City c" +
                        " JOIN FETCH c.country ct" +
                        " JOIN FETCH ct.languages" +
                        " WHERE c.id = :ID");
        query.setParameter("ID", id);
        return query.getSingleResult();
    }
}
