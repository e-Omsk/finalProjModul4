package com.javarush.DAO;

import com.javarush.domain.Country;
import org.hibernate.Query;
import org.hibernate.SessionFactory;

import java.util.List;

public class CountryDAO {

    private final SessionFactory sessionFactory;

    public CountryDAO(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public List<Country> getAll() {
        Query<Country> query =sessionFactory
                .getCurrentSession()
                .createQuery("SELECT c FROM Country c JOIN fetch c.languages", Country.class);

        return query.list();
    }
}
