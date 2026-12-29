package kz.mortcode.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Query;
import kz.mortcode.entity.Record;
import kz.mortcode.entity.RecordStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Repository
public class RecordDao {
    private final EntityManagerFactory entityManagerFactory;

    @Autowired
    public RecordDao(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    public List<Record> findAllRecords(){
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        try{
            entityManager.getTransaction().begin();

            Query query = entityManager.createQuery("SELECT r FROM Record r");
            List<Record> records = query.getResultList();

            entityManager.getTransaction().commit();
            return records;
        } catch (Exception exception) {
            exception.printStackTrace();
            if(entityManager.getTransaction().isActive())
                entityManager.getTransaction().rollback();
            return Collections.emptyList();
        } finally {
            entityManager.close();
            System.out.println("Connection is closed!");
        }
    }

    public void saveRecord(Record record) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        try{
            entityManager.getTransaction().begin();
            entityManager.persist(record);
            entityManager.getTransaction().commit();
        } catch (Exception exception) {
            exception.printStackTrace();
            if(entityManager.getTransaction().isActive())
                entityManager.getTransaction().rollback();

        } finally {
            entityManager.close();
            System.out.println("Connection is closed!");
        }
    }

    public void updateRecordStatus(int id, RecordStatus newStatus){
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        try{
            entityManager.getTransaction().begin();

//            Record record = entityManager.find(Record.class, id);
//            record.setStatus(newStatus);
//            entityManager.merge(record);  ! С лишним селектом !

            Query query = entityManager.createQuery("UPDATE Record SET status = :status WHERE id = :id");
            query.setParameter("status", newStatus);
            query.setParameter("id", id);
            query.executeUpdate();

            entityManager.getTransaction().commit();
        } catch (Exception exception) {
            exception.printStackTrace();
            if(entityManager.getTransaction().isActive())
                entityManager.getTransaction().rollback();
        } finally {
            entityManager.close();
            System.out.println("Connection is closed!");
        }
    }

    public void deleteRecord(int id){
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        try{
            entityManager.getTransaction().begin();

            Query query = entityManager.createQuery("DELETE FROM Record WHERE id = :id");
            query.setParameter("id", id);
            query.executeUpdate();

            entityManager.getTransaction().commit();
        } catch (Exception exception) {
            exception.printStackTrace();
            if(entityManager.getTransaction().isActive())
                entityManager.getTransaction().rollback();
        } finally {
            entityManager.close();
            System.out.println("Connection is closed!");
        }
    }
}
