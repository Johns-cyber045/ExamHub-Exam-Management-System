package util;

/** An entry for a combo box: shows a label, carries a database id. */
public class Item {
    private final Object id;
    private final String label;

    public Item(Object id, String label) {
        this.id = id;
        this.label = label;
    }

    public Object getId() { return id; }

    @Override
    public String toString() { return label; }
}
