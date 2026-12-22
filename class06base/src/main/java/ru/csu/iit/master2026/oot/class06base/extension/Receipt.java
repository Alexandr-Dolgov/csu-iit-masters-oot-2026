package ru.csu.iit.master2026.oot.class06base.extension;

/** Касса печатает чек прямо в консоль: результат виден только в System.out. */
public final class Receipt {

    private long total;

    public void add(String item, long rubles) {
        total += rubles;
        System.out.println(item + " — " + rubles + " руб.");
    }

    public void close() {
        System.out.println("ИТОГО: " + total + " руб.");
    }
}
