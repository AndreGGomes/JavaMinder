package javaminnder.repository;

import java.util.List;
import java.util.Optional;
import javaminnder.model.BaseEntity;

/**
 * Contrato de persistência do JavaMinder.
 *
 * <p>Toda implementação (hoje JSON em arquivo) precisa oferecer estas operações,
 * o que permite trocar o armazenamento sem mexer nos serviços.</p>
 *
 * @param <T> tipo da entidade persistida
 */
public interface Repository<T extends BaseEntity> {

    /*@ 
    @ public behavior
    @   requires entity != null;
    @   assignable \everything;
    @   ensures \result != null;
    @   signals (Exception e) e instanceof RuntimeException;
    @*/
    T save(T entity);
    
    /*@ 
    @ public behavior
    @   requires entity != null;
    @   requires entity.hasId;
    @   assignable \everything;
    @   ensures \result != null;
    @   signals (Exception e) e instanceof RuntimeException;
    @*/
    T update(T entity);

    /*@ 
      @ public normal_behavior
      @   ensures \result != null;
      @*/
    public /*@ pure @*/ Optional<T> findById(long id);

    /*@ 
      @ public normal_behavior
      @   ensures \result != null;
      @*/
    public /*@ pure @*/ List<T> findAll();

    /*@ 
    @ public behavior
    @   requires id > 0;
    @   assignable \everything;
    @   signals (Exception e) e instanceof RuntimeException;
    @*/
    boolean deleteById(long id);

    /*@ 
    @ public behavior
    @   ensures \result >= 0;
    @   assignable \everything;
    @   signals (Exception e) e instanceof RuntimeException;
    @*/
    public int count();
}