package javaminnder.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javaminnder.model.BillingCycle;
import javaminnder.model.Subscription;
import javaminnder.model.User;

/** Agregações usadas pelo painel e pelos relatórios. */
public class DashboardService {

    private final /*@ spec_public @*/ SubscriptionService subscriptions;

    //@ public invariant subscriptions != null;

    /*@ public normal_behavior
      @   requires subscriptions != null;
      @   ensures this.subscriptions == subscriptions;
      @*/
    public DashboardService(SubscriptionService subscriptions) {
        this.subscriptions = subscriptions;
    }

    /** Soma do equivalente mensal de todas as assinaturas ativas/cobráveis do usuário. */
    /*@ public behavior
      @   requires user != null;
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    public BigDecimal monthlyTotal(User user) {
        return total(user, true);
    }

    /** Soma do equivalente anual de todas as assinaturas ativas/cobráveis do usuário. */
    /*@ public behavior
      @   requires user != null;
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    public BigDecimal yearlyTotal(User user) {
        return total(user, false);
    }

    /** Quantidade de assinaturas ativas/cobráveis do usuário. */
    /*@ public behavior
      @   requires user != null;
      @   assignable \everything;
      @   ensures \result >= 0;
      @*/
    public long billableCount(User user) {
        return Math.max(0, subscriptions.listBillableFor(user).size());
    }

    /** Quantidade total de assinaturas cadastradas pelo usuário (ativas, pausadas ou canceladas). */
    /*@ public behavior
      @   requires user != null;
      @   assignable \everything;
      @   ensures \result >= 0;
      @*/
    public long totalCount(User user) {
        return Math.max(0, subscriptions.listFor(user).size());
    }

    /** Assinatura cobrável com a data de vencimento mais próxima a partir de hoje. */
    /*@ public behavior
      @   requires user != null;
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    public Optional<Subscription> nextBilling(User user) {
        LocalDate today = LocalDate.now();
        List<Subscription> billable = subscriptions.listBillableFor(user);
        int size = Math.max(0, billable.size());
        /*@ nullable @*/ Subscription earliest = null;
        /*@ nullable @*/ LocalDate earliestDate = null;
        //@ maintaining 0 <= i && i <= size;
        //@ maintaining (earliest == null) <==> (earliestDate == null);
        //@ maintaining earliest != null ==> (\exists int k; 0 <= k && k < i; billable.get(k) == earliest);
        //@ loop_modifies i, earliest, earliestDate;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            /*@ nullable @*/ Subscription current = billable.get(i);
            if (current == null) {
                continue;
            }
            /*@ nullable @*/ LocalDate date = current.getNextBillingDate();
            if (date != null && !date.isBefore(today)) {
                if (earliestDate == null || date.isBefore(earliestDate)) {
                    earliest = current;
                    earliestDate = date;
                }
            }
        }
        return earliest == null ? Optional.empty() : Optional.of(earliest);
    }

    /** Cobranças previstas nos próximos {@code days} dias (inclusive hoje e o limite). */
    /*@ public behavior
      @   requires user != null;
      @   requires days >= 0;
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures (\forall int k; 0 <= k && k < \result.size();
      @       \result.get(k) != null && \result.get(k).nextBillingDate != null);
      @*/
    public List<Subscription> upcoming(User user, int days) {
        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(days);
        List<Subscription> billable = subscriptions.listBillableFor(user);
        int size = Math.max(0, billable.size());
        List<Subscription> result = new ArrayList<>(size);
        //@ maintaining 0 <= i && i <= size;
        //@ maintaining (\forall int k; 0 <= k && k < result.size();
        //@     result.get(k) != null && result.get(k).nextBillingDate != null);
        //@ loop_modifies i, result.objectState;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            /*@ nullable @*/ Subscription current = billable.get(i);
            if (current == null) {
                continue;
            }
            /*@ nullable @*/ LocalDate date = current.getNextBillingDate();
            if (date != null && !date.isBefore(today) && !date.isAfter(limit)) {
                result.add(current);
            }
        }
        sortByNextBillingDateAsc(result);
        return result;
    }

    /** Retorna até {@code max(limit, 1)} assinaturas cobráveis de maior custo mensal. */
    /*@ public behavior
      @   requires user != null;
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures \result.size() <= (limit > 1 ? limit : 1);
      @*/
    public List<Subscription> topExpenses(User user, int limit) {
        int cap = limit > 1 ? limit : 1;
        List<Subscription> billable = subscriptions.listBillableFor(user);
        int size = Math.max(0, billable.size());
        List<Subscription> candidates = new ArrayList<>(size);
        //@ maintaining 0 <= i && i <= size;
        //@ loop_modifies i, candidates.objectState;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            /*@ nullable @*/ Subscription current = billable.get(i);
            if (current != null && current.monthlyEquivalent() != null) {
                candidates.add(current);
            }
        }
        sortByMonthlyEquivalentDesc(candidates);
        int take = Math.min(cap, Math.max(0, candidates.size()));
        List<Subscription> top = new ArrayList<>(take);
        //@ maintaining 0 <= i && i <= take;
        //@ maintaining top.size() == i;
        //@ loop_modifies i, top.objectState;
        //@ decreases take - i;
        for (int i = 0; i < take; i++) {
            /*@ nullable @*/ Subscription item = candidates.get(i);
            if (item != null) {
                top.add(item);
            }
        }
        return top;
    }

    /** Total mensal agrupado por ciclo de cobrança (sempre com todos os ciclos inicializados). */
    /*@ public behavior
      @   requires user != null;
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    public Map<BillingCycle, BigDecimal> totalsByCycle(User user) {
        Map<BillingCycle, BigDecimal> totals = new EnumMap<>(BillingCycle.class);
        BillingCycle[] cycles = BillingCycle.values();
        //@ maintaining 0 <= i && i <= cycles.length;
        //@ loop_modifies i, totals.objectState;
        //@ decreases cycles.length - i;
        for (int i = 0; i < cycles.length; i++) {
            BillingCycle cycle = cycles[i];
            if (cycle != null) {
                totals.put(cycle, zeroMoney());
            }
        }
        List<Subscription> billable = subscriptions.listBillableFor(user);
        int size = Math.max(0, billable.size());
        //@ maintaining 0 <= i && i <= size;
        //@ loop_modifies i, totals.objectState;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            /*@ nullable @*/ Subscription subscription = billable.get(i);
            if (subscription == null) {
                continue;
            }
            /*@ nullable @*/ BillingCycle cycle = subscription.getCycle();
            /*@ nullable @*/ BigDecimal equivalent = subscription.monthlyEquivalent();
            if (cycle != null && equivalent != null) {
                /*@ nullable @*/ BigDecimal existing = totals.get(cycle);
                BigDecimal base = existing != null ? existing : zeroMoney();
                totals.put(cycle, base.add(equivalent));
            }
        }
        return totals;
    }

    /*@ private behavior
      @   requires user != null;
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    private BigDecimal total(User user, boolean monthly) {
        BigDecimal sum = zeroMoney();
        List<Subscription> billable = subscriptions.listBillableFor(user);
        int size = Math.max(0, billable.size());
        //@ maintaining 0 <= i && i <= size;
        //@ maintaining sum != null;
        //@ loop_modifies i, sum;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            /*@ nullable @*/ Subscription subscription = billable.get(i);
            if (subscription == null) {
                continue;
            }
            /*@ nullable @*/ BigDecimal value = monthly
                    ? subscription.monthlyEquivalent()
                    : subscription.yearlyEquivalent();
            if (value != null) {
                sum = sum.add(value);
            }
        }
        return sum;
    }

    /*@ private behavior
      @   assignable \nothing;
      @   ensures \result != null;
      @*/
    private static BigDecimal zeroMoney() {
        return BigDecimal.valueOf(0L, 2);
    }

    /*@ private behavior
      @   requires list != null;
      @   assignable list.objectState;
      @   ensures list.size() == \old(list.size());
      @*/
    private static void sortByNextBillingDateAsc(List<Subscription> list) {
        int size = Math.max(0, list.size());
        if (size <= 1) {
            return;
        }
        //@ maintaining 1 <= i && i <= size;
        //@ maintaining list.size() == size;
        //@ loop_modifies i, list.objectState;
        //@ decreases size - i;
        for (int i = 1; i < size; i++) {
            /*@ nullable @*/ Subscription key = list.get(i);
            if (key == null || key.getNextBillingDate() == null) {
                continue;
            }
            LocalDate keyDate = key.getNextBillingDate();
            int j = i - 1;
            //@ maintaining -1 <= j && j < i;
            //@ maintaining list.size() == size;
            //@ loop_modifies j, list.objectState;
            //@ decreases j + 1;
            while (j >= 0) {
                /*@ nullable @*/ Subscription prev = list.get(j);
                /*@ nullable @*/ LocalDate prevDate = prev != null ? prev.getNextBillingDate() : null;
                if (prevDate != null && prevDate.isAfter(keyDate)) {
                    list.set(j + 1, prev);
                    j--;
                } else {
                    break;
                }
            }
            list.set(j + 1, key);
        }
    }

    /*@ private behavior
      @   requires list != null;
      @   assignable list.objectState;
      @   ensures list.size() == \old(list.size());
      @*/
    private static void sortByMonthlyEquivalentDesc(List<Subscription> list) {
        int size = Math.max(0, list.size());
        if (size <= 1) {
            return;
        }
        //@ maintaining 1 <= i && i <= size;
        //@ maintaining list.size() == size;
        //@ loop_modifies i, list.objectState;
        //@ decreases size - i;
        for (int i = 1; i < size; i++) {
            /*@ nullable @*/ Subscription key = list.get(i);
            if (key == null || key.monthlyEquivalent() == null) {
                continue;
            }
            BigDecimal keyAmount = key.monthlyEquivalent();
            int j = i - 1;
            //@ maintaining -1 <= j && j < i;
            //@ maintaining list.size() == size;
            //@ loop_modifies j, list.objectState;
            //@ decreases j + 1;
            while (j >= 0) {
                /*@ nullable @*/ Subscription prev = list.get(j);
                /*@ nullable @*/ BigDecimal prevAmount = prev != null ? prev.monthlyEquivalent() : null;
                if (prevAmount != null && prevAmount.compareTo(keyAmount) < 0) {
                    list.set(j + 1, prev);
                    j--;
                } else {
                    break;
                }
            }
            list.set(j + 1, key);
        }
    }
}