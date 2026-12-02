package javaminnder.repository;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import javaminnder.exception.NotFoundException;
import javaminnder.model.BaseEntity;
import javaminnder.storage.Json;
import javaminnder.storage.JsonFileStorage;

/**
 * Repositório genérico com persistência em um único arquivo JSON.
 *
 * <p>A classe concentra o que é comum a qualquer entidade: controle de ids,
 * carregamento sob demanda, gravação atômica e busca por id. As subclasses
 * apenas traduzem a entidade para/de {@code Map<String, Object>}.</p>
 *
 * @param <T> tipo da entidade
 */
public abstract class AbstractJsonRepository<T extends BaseEntity> implements Repository<T> {

    private /*@ spec_public @*/ final Path file;
    private /*@ spec_public @*/ final List<T> items;
    private /*@ spec_public @*/ boolean loaded;

    /*@ protected behavior
      @   requires file != null;
      @   assignable \everything;
      @   ensures this.file == file;
      @*/
    protected AbstractJsonRepository(Path file) {
        this.file = file;
        this.items = new ArrayList<>();
        ensureLoaded();
    }

    /*@ protected behavior
      @   requires data != null;
      @   assignable \nothing;
      @   ensures \result != null;
      @*/
    protected abstract T fromJson(Map<String, Object> data);

    /*@ protected behavior
      @   requires entity != null;
      @   assignable \nothing;
      @   ensures \result != null;
      @*/
    protected abstract Map<String, Object> toJson(T entity);

    /** Nome singular usado nas mensagens de erro. */
    /*@ protected normal_behavior
      @   assignable \nothing;
      @   ensures \result != null;
      @*/
    protected abstract /*@ pure @*/ String entityName();

    /*@ public normal_behavior
      @   ensures \result == file;
      @*/
    public /*@ pure @*/ Path storageFile() {
        return file;
    }

    /*@ also
      @ public normal_behavior
      @   ensures \result != null;
      @*/
    @Override
    public List<T> findAll() {
        return new ArrayList<>(items);
    }

    /*@ also
      @ public normal_behavior
      @   ensures \result != null;
      @*/
    @Override
    public Optional<T> findById(long id) {
        int size = Math.max(0, items.size());
        //@ maintaining 0 <= i && i <= size;
        //@ loop_modifies i;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            T item = items.get(i);
            if (item != null) {
                /*@ nullable @*/ Long itemId = item.getId();
                if (itemId != null && itemId.longValue() == id) {
                    return Optional.of(item);
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public T save(T entity) {
        ensureLoaded();
        if (entity.getId() == null) {
            entity.setId(nextId());
        }
        LocalDateTime now = LocalDateTime.now();
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(now);
        }
        entity.setUpdatedAt(now);
        items.add(entity);
        flush();
        return entity;
    }

    /*@ also
      @ public behavior
      @   requires entity != null;
      @   requires entity.hasId;
      @   assignable \everything;
      @   ensures \result == entity;
      @*/
    @Override
    public T update(T entity) {
        ensureLoaded();
        int size = Math.max(0, items.size());
        int foundIndex = -1;
        //@ maintaining 0 <= index && index <= size;
        //@ maintaining -1 <= foundIndex && foundIndex < size;
        //@ loop_modifies index, foundIndex;
        //@ decreases size - index;
        for (int index = 0; index < size; index++) {
            T current = items.get(index);
            if (current != null && Objects.equals(current.getId(), entity.getId())) {
                foundIndex = index;
                break;
            }
        }
        if (foundIndex >= 0) {
            T current = items.get(foundIndex);
            entity.setCreatedAt(current != null ? current.getCreatedAt() : null);
            entity.setUpdatedAt(LocalDateTime.now());
            items.set(foundIndex, entity);
            flush();
            return entity;
        }
        throw new NotFoundException(entityName() + " não encontrado: id " + entity.getId());
    }

    /*@ also
      @ public behavior
      @   requires id > 0;
      @   assignable \everything;
      @*/
    @Override
    public boolean deleteById(long id) {
        ensureLoaded();
        int size = Math.max(0, items.size());
        List<T> kept = new ArrayList<>(size);
        boolean removed = false;
        //@ maintaining 0 <= i && i <= size;
        //@ loop_modifies i, removed, kept.objectState;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            T item = items.get(i);
            if (item != null) {
                /*@ nullable @*/ Long itemId = item.getId();
                if (itemId != null && itemId.longValue() == id) {
                    removed = true;
                } else {
                    kept.add(item);
                }
            }
        }
        if (removed) {
            items.clear();
            int keptSize = Math.max(0, kept.size());
            //@ maintaining 0 <= k && k <= keptSize;
            //@ loop_modifies k, items.objectState;
            //@ decreases keptSize - k;
            for (int k = 0; k < keptSize; k++) {
                T entry = kept.get(k);
                if (entry != null) {
                    items.add(entry);
                }
            }
            flush();
        }
        return removed;
    }


    @Override
    public int count() {
        ensureLoaded();
        return Math.max(0, items.size());
    }

    /*@ protected behavior
      @   assignable \everything;
      @*/
    protected long nextId() {
        ensureLoaded();
        long max = 0L;
        int size = Math.max(0, items.size());
        //@ maintaining 0 <= i && i <= size;
        //@ maintaining max >= 0L;
        //@ loop_modifies i, max;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            T item = items.get(i);
            if (item != null) {
                /*@ nullable @*/ Long itemId = item.getId();
                if (itemId != null && itemId.longValue() > max) {
                    max = itemId.longValue();
                }
            }
        }
        return max < Long.MAX_VALUE ? max + 1L : Long.MAX_VALUE;
    }

    /*@ protected behavior
      @   requires data != null && key != null;
      @   assignable \nothing;
      @*/
    protected static /*@ nullable @*/ LocalDateTime dateTimeValue(Map<String, Object> data, String key) {
        /*@ nullable @*/ Object value = data.get(key);
        return value == null ? null : LocalDateTime.parse(String.valueOf(value));
    }

    /*@ protected behavior
      @   requires data != null && key != null;
      @   assignable \nothing;
      @*/
    protected static /*@ nullable @*/ LocalDate dateValue(Map<String, Object> data, String key) {
        /*@ nullable @*/ Object value = data.get(key);
        return value == null ? null : LocalDate.parse(String.valueOf(value));
    }

    /*@ private behavior
      @   assignable \everything;
      @   ensures loaded;
      @*/
    private void ensureLoaded() {
        if (loaded) {
            return;
        }
        /*@ nullable @*/ String content = readFileContent();
        if (content == null || content.isBlank()) {
            loaded = true;
            return;
        }
        Object parsed = Json.parse(content);
        if (!(parsed instanceof List<?> list)) {
            throw new IllegalStateException(
                    "O arquivo " + file + " deveria conter uma lista JSON.");
        }
        int size = Math.max(0, list.size());
        //@ maintaining 0 <= i && i <= size;
        //@ loop_modifies \everything;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            Object entry = list.get(i);
            if (entry != null) {
                items.add(fromJson(Json.asObject(entry)));
            }
        }
        loaded = true;
    }

    /** Grava todo o conteúdo em disco de forma atômica (arquivo temporário + move). */
    /*@ protected behavior
      @   assignable \everything;
      @*/
    protected void flush() {
        int size = Math.max(0, items.size());
        List<Object> payload = new ArrayList<>(size);
        //@ maintaining 0 <= i && i <= size;
        //@ loop_modifies i, payload.objectState;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            T item = items.get(i);
            if (item != null) {
                payload.add(toJson(item));
            }
        }
        writeFileContent(Json.stringify(payload));
    }

    /*@ private behavior
      @*/
    private /*@ skipesc nullable @*/ String readFileContent() {
        return JsonFileStorage.readIfExists(file);
    }

    /*@ private behavior
      @*/
    private /*@ skipesc @*/ void writeFileContent(String serializedJson) {
        JsonFileStorage.writeAtomic(file, serializedJson);
    }
}