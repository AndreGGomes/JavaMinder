package javaminnder.repository;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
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
    protected /*@ skipesc @*/ Subscription fromJson(Map<String, Object> data) {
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

    @Override
    protected /*@ skipesc @*/ Map<String, Object> toJson(Subscription subscription) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", subscription.getId());
        data.put("userId", subscription.getUserId());
        data.put("name", subscription.getName());
        data.put("price", subscription.getPrice().toPlainString());
        data.put("cycle", subscription.getCycle().name());
        data.put("status", subscription.getStatus().name());
        data.put("nextBillingDate", String.valueOf(subscription.getNextBillingDate()));
        data.put("notes", subscription.getNotes());
        data.put("createdAt", String.valueOf(subscription.getCreatedAt()));
        data.put("updatedAt", String.valueOf(subscription.getUpdatedAt()));
        return data;
    }
}