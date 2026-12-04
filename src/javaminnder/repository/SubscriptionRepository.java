package javaminnder.repository;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javaminnder.model.BillingCycle;
import javaminnder.model.Subscription;
import javaminnder.model.SubscriptionStatus;
import javaminnder.storage.Json;

/** Persiste assinaturas em {@code subscriptions.json}. */
public class SubscriptionRepository extends AbstractJsonRepository<Subscription> {

    /*@ public behavior
      @   requires file != null;
      @*/
    public SubscriptionRepository(Path file) {
        super(file);
    }

    /*@ public behavior
      @   assignable \everything;
      @   ensures \result != null;
      @   signals_only RuntimeException;
      @   signals (RuntimeException e) true;
      @*/
    public List<Subscription> findByUserId(long userId) {
        List<Subscription> subscriptions = findAll();
        int size = Math.max(0, subscriptions.size());
        Subscription[] buffer = new Subscription[size];
        int count = 0;

        //@ maintaining 0 <= index && index <= size;
        //@ maintaining 0 <= count && count <= index;
        //@ maintaining (\forall int i; 0 <= i && i < count; buffer[i] != null);
        //@ loop_modifies index, count, buffer[*];
        //@ decreases size - index;
        for (int index = 0; index < size; index++) {
            Subscription subscription = subscriptions.get(index);
            if (subscription != null) {
                /*@ nullable @*/ Long current = subscription.getUserId();
                if (current != null && current.longValue() == userId) {
                    buffer[count] = subscription;
                    count++;
                }
            }
        }

        List<Subscription> found = new ArrayList<>();
        //@ maintaining 0 <= k && k <= count;
        //@ maintaining (\forall int i; 0 <= i && i < count; buffer[i] != null);
        //@ loop_modifies k, found.*;
        //@ decreases count - k;
        for (int k = 0; k < count; k++) {
            //@ assert buffer[k] != null;
            found.add(buffer[k]);
        }
        return found;
    }

    /*@ also
      @ protected normal_behavior
      @   assignable \nothing;
      @   ensures \result != null;
      @*/
    @Override
    protected /*@ pure @*/ String entityName() {
        return "Assinatura";
    }

    @Override
    protected Subscription fromJson(Map<String, Object> data) {
        SubscriptionStatus status = SubscriptionStatus.valueOf(
                Json.getString(data, "status") == null
                        ? SubscriptionStatus.ACTIVE.name()
                        : Json.getString(data, "status"));
        Subscription subscription = new Subscription(
                Json.getLong(data, "userId", 0L),
                Json.getString(data, "name"),
                new BigDecimal(Json.getString(data, "price")),
                BillingCycle.valueOf(Json.getString(data, "cycle")),
                status,
                dateValue(data, "nextBillingDate"),
                Json.getString(data, "notes"));
        subscription.setId(Json.getLong(data, "id", 0L));
        subscription.setCreatedAt(dateTimeValue(data, "createdAt"));
        subscription.setUpdatedAt(dateTimeValue(data, "updatedAt"));
        return subscription;
    }

    /*@ also
      @ protected behavior
      @   requires subscription != null;
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    @Override
    protected Map<String, Object> toJson(Subscription subscription) {
        Map<String, Object> data = new HashMap<>();
        putField(data, "id", subscription.getId());
        putField(data, "userId", subscription.getUserId());
        putField(data, "name", subscription.getName());
        /*@ nullable @*/ BigDecimal price = subscription.getPrice();
        putField(data, "price", price == null ? null : price.toPlainString());
        /*@ nullable @*/ BillingCycle cycle = subscription.getCycle();
        putField(data, "cycle", cycle == null ? null : cycle.name());
        /*@ nullable @*/ SubscriptionStatus status = subscription.getStatus();
        putField(data, "status", status == null ? null : status.name());
        /*@ nullable @*/ java.time.LocalDate nextBillingDate = subscription.getNextBillingDate();
        putField(data, "nextBillingDate", nextBillingDate == null ? "null" : nextBillingDate.toString());
        putField(data, "notes", subscription.getNotes());
        /*@ nullable @*/ java.time.LocalDateTime createdAt = subscription.getCreatedAt();
        /*@ nullable @*/ java.time.LocalDateTime updatedAt = subscription.getUpdatedAt();
        putField(data, "createdAt", createdAt == null ? "null" : createdAt.toString());
        putField(data, "updatedAt", updatedAt == null ? "null" : updatedAt.toString());
        return data;
    }

    /*@ private normal_behavior
      @   requires data != null && key != null;
      @   assignable data.objectState;
      @*/
    private static void putField(
            Map<String, Object> data,
            String key,
            /*@ nullable @*/ Object value) {
        if (value != null) {
            data.put(key, value);
        }
    }
}