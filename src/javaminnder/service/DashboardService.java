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
      @   ensures (\forall int k; 0 <= k && k < \result.size() - 1;
      @       \result.get(k).nextBillingDate.toEpochDay()
      @           <= \result.get(k + 1).nextBillingDate.toEpochDay());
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

    /*@ private normal_behavior
      @   requires sub != null;
      @   assignable \nothing;
      @   ensures \result != null;
      @*/
    private static /*@ spec_public spec_pure @*/ BigDecimal monthlyOf(Subscription sub) {
        return sub.monthlyEquivalent();
    }

    /*@ private behavior
      @   requires amount != null;
      @   assignable \nothing;
      @*/
    private static /*@ spec_public pure @*/ long toCents(BigDecimal amount) {
        return ((Number) amount.movePointRight(2)).longValue();
    }
    
    /** Retorna até {@code max(limit, 1)} assinaturas cobráveis de maior custo mensal. */
    /*@ public behavior
      @   requires user != null;
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures \result.size() <= (limit > 1 ? limit : 1);
      @   ensures (\forall int k; 0 <= k && k < \result.size();
      @       \result.get(k) != null && monthlyOf(\result.get(k)) != null);
      @   ensures (\forall int k; 0 <= k && k < \result.size() - 1;
      @       toCents(monthlyOf(\result.get(k)))
      @           >= toCents(monthlyOf(\result.get(k + 1))));
      @*/
    public List<Subscription> topExpenses(User user, int limit) {
        int cap = limit > 1 ? limit : 1;
        List<Subscription> billable = subscriptions.listBillableFor(user);
        int size = Math.max(0, billable.size());
        List<Subscription> candidates = new ArrayList<>(size);
        //@ maintaining 0 <= i && i <= size;
        //@ maintaining (\forall int k; 0 <= k && k < candidates.size();
        //@     candidates.get(k) != null);
        //@ loop_modifies i, candidates.objectState;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            /*@ nullable @*/ Subscription current = billable.get(i);
            if (current != null) {
                candidates.add(current);
            }
        }
        //@ assert (\forall int k; 0 <= k && k < candidates.size();
        //@     candidates.get(k) != null && monthlyOf(candidates.get(k)) != null);
        sortByMonthlyEquivalentDesc(candidates);
        int take = Math.min(cap, Math.max(0, candidates.size()));
        List<Subscription> top = new ArrayList<>(take);
        //@ maintaining 0 <= i && i <= take;
        //@ maintaining top.size() == i;
        //@ maintaining (\forall int k; 0 <= k && k < i;
        //@     top.get(k) == candidates.get(k)
        //@         && top.get(k) != null && monthlyOf(top.get(k)) != null);
        //@ loop_modifies i, top.objectState;
        //@ decreases take - i;
        for (int i = 0; i < take; i++) {
            //@ assert candidates.get(i) != null && monthlyOf(candidates.get(i)) != null;
            Subscription item = candidates.get(i);
            top.add(item);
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
      @   requires (\forall int k; 0 <= k && k < list.size();
      @       list.get(k) != null && list.get(k).nextBillingDate != null);
      @   assignable list.objectState;
      @   ensures list.size() == \old(list.size());
      @   ensures (\forall int k; 0 <= k && k < list.size();
      @       list.get(k) != null && list.get(k).nextBillingDate != null);
      @   ensures (\forall int k; 0 <= k && k < list.size() - 1;
      @       list.get(k).nextBillingDate.toEpochDay()
      @           <= list.get(k + 1).nextBillingDate.toEpochDay());
      @*/
    private static void sortByNextBillingDateAsc(List<Subscription> list) {
        int size = list.size();
        if (size < 0) {
            return;
        }
        //@ assert size >= 0 && size == list.size();

        Subscription[] arr = new Subscription[size];
        LocalDate[] dates = new LocalDate[size];
        long[] epochs = new long[size];

        //@ maintaining 0 <= i && i <= size;
        //@ maintaining list.size() == size;
        //@ maintaining (\forall int k; 0 <= k && k < size;
        //@     list.get(k) != null && list.get(k).nextBillingDate != null);
        //@ maintaining (\forall int k; 0 <= k && k < i;
        //@     arr[k] != null && dates[k] != null
        //@         && arr[k].nextBillingDate == dates[k]
        //@         && epochs[k] == dates[k].toEpochDay());
        //@ loop_modifies i, arr[*], dates[*], epochs[*];
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            //@ assert list.get(i) != null && list.get(i).nextBillingDate != null;
            Subscription sub = list.get(i);
            LocalDate date = sub.getNextBillingDate();
            //@ assert date != null && date == sub.nextBillingDate;
            arr[i] = sub;
            dates[i] = date;
            epochs[i] = date.toEpochDay();
        }

        //@ maintaining 0 <= i && i <= size;
        //@ maintaining (\forall int k; 0 <= k && k < size;
        //@     arr[k] != null && dates[k] != null
        //@         && arr[k].nextBillingDate == dates[k]
        //@         && epochs[k] == dates[k].toEpochDay());
        //@ maintaining (\forall int a, b; 0 <= a && a < i && a < b && b < size; epochs[a] <= epochs[b]);
        //@ loop_modifies i, arr[*], dates[*], epochs[*];
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            int minIdx = i;
            //@ maintaining i + 1 <= j && j <= size;
            //@ maintaining i <= minIdx && minIdx < size;
            //@ maintaining (\forall int k; i <= k && k < j; epochs[minIdx] <= epochs[k]);
            //@ loop_modifies j, minIdx;
            //@ decreases size - j;
            for (int j = i + 1; j < size; j++) {
                if (epochs[j] < epochs[minIdx]) {
                    minIdx = j;
                }
            }
            Subscription tmpSub = arr[i];
            arr[i] = arr[minIdx];
            arr[minIdx] = tmpSub;

            LocalDate tmpDate = dates[i];
            dates[i] = dates[minIdx];
            dates[minIdx] = tmpDate;

            long tmpEpoch = epochs[i];
            epochs[i] = epochs[minIdx];
            epochs[minIdx] = tmpEpoch;
        }

        list.clear();
        //@ maintaining 0 <= i && i <= size;
        //@ maintaining list.size() == i;
        //@ maintaining (\forall int k; 0 <= k && k < i; list.get(k) == arr[k]);
        //@ loop_modifies i, list.objectState;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            list.add(arr[i]);
        }

        //@ assert (\forall int k; 0 <= k && k < size - 1; epochs[k] <= epochs[k + 1]);
        //@ assert (\forall int k; 0 <= k && k < size;
        //@     list.get(k) != null && list.get(k).nextBillingDate != null
        //@         && list.get(k).nextBillingDate.toEpochDay() == epochs[k]);
    }

    /*@ private behavior
      @   requires list != null;
      @   requires (\forall int k; 0 <= k && k < list.size();
      @       list.get(k) != null && monthlyOf(list.get(k)) != null);
      @   assignable list.objectState;
      @   ensures list.size() == \old(list.size());
      @   ensures (\forall int k; 0 <= k && k < list.size();
      @       list.get(k) != null && monthlyOf(list.get(k)) != null);
      @   ensures (\forall int k; 0 <= k && k < list.size() - 1;
      @       toCents(monthlyOf(list.get(k)))
      @           >= toCents(monthlyOf(list.get(k + 1))));
      @*/
    private static void sortByMonthlyEquivalentDesc(List<Subscription> list) {
        int size = list.size();
        if (size < 0) {
            return;
        }
        //@ assert size >= 0 && size == list.size();

        Subscription[] arr = new Subscription[size];
        BigDecimal[] amounts = new BigDecimal[size];
        long[] cents = new long[size];

        //@ maintaining 0 <= i && i <= size;
        //@ maintaining list.size() == size;
        //@ maintaining (\forall int k; 0 <= k && k < size;
        //@     list.get(k) != null && monthlyOf(list.get(k)) != null);
        //@ maintaining (\forall int k; 0 <= k && k < i;
        //@     arr[k] != null && amounts[k] != null
        //@         && monthlyOf(arr[k]) == amounts[k]
        //@         && cents[k] == toCents(amounts[k]));
        //@ loop_modifies i, arr[*], amounts[*], cents[*];
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            //@ assert list.get(i) != null && monthlyOf(list.get(i)) != null;
            Subscription sub = list.get(i);
            BigDecimal amount = monthlyOf(sub);
            //@ assert amount != null;
            arr[i] = sub;
            amounts[i] = amount;
            cents[i] = toCents(amount);
        }

        //@ maintaining 0 <= i && i <= size;
        //@ maintaining (\forall int k; 0 <= k && k < size;
        //@     arr[k] != null && amounts[k] != null
        //@         && monthlyOf(arr[k]) == amounts[k]
        //@         && cents[k] == toCents(amounts[k]));
        //@ maintaining (\forall int a, b; 0 <= a && a < i && a < b && b < size; cents[a] >= cents[b]);
        //@ loop_modifies i, arr[*], amounts[*], cents[*];
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            int maxIdx = i;
            //@ maintaining i + 1 <= j && j <= size;
            //@ maintaining i <= maxIdx && maxIdx < size;
            //@ maintaining (\forall int k; i <= k && k < j; cents[maxIdx] >= cents[k]);
            //@ loop_modifies j, maxIdx;
            //@ decreases size - j;
            for (int j = i + 1; j < size; j++) {
                if (cents[j] > cents[maxIdx]) {
                    maxIdx = j;
                }
            }
            Subscription tmpSub = arr[i];
            arr[i] = arr[maxIdx];
            arr[maxIdx] = tmpSub;

            BigDecimal tmpAmount = amounts[i];
            amounts[i] = amounts[maxIdx];
            amounts[maxIdx] = tmpAmount;

            long tmpCents = cents[i];
            cents[i] = cents[maxIdx];
            cents[maxIdx] = tmpCents;
        }

        list.clear();
        //@ maintaining 0 <= i && i <= size;
        //@ maintaining list.size() == i;
        //@ maintaining (\forall int k; 0 <= k && k < i; list.get(k) == arr[k]);
        //@ loop_modifies i, list.objectState;
        //@ decreases size - i;
        for (int i = 0; i < size; i++) {
            list.add(arr[i]);
        }

        //@ assert (\forall int k; 0 <= k && k < size - 1; cents[k] >= cents[k + 1]);
        //@ assert (\forall int k; 0 <= k && k < size;
        //@     list.get(k) != null && monthlyOf(list.get(k)) != null
        //@         && toCents(monthlyOf(list.get(k))) == cents[k]);
    }
}