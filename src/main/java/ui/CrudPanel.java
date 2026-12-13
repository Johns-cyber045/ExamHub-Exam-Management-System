package ui;

import db.Db;
import util.Item;
import util.PasswordUtil;
import util.Theme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Time;
import java.util.Arrays;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * A ready-made admin screen: an "add record" form on top and a searchable table below.
 * The first {@code keyCols} columns of the SELECT are treated as hidden key columns
 * (used to delete the selected row).
 */
public class CrudPanel extends JPanel {

    public interface Action {
        void run() throws Exception;
    }

    public enum Type { TEXT, PASSWORD, NUMBER, DATE, TIME, CHOICE, LOOKUP }

    /** Describes one input in the form. */
    public static class Field {
        final String label;
        final Type type;
        final String[] options;
        final String lookupSql;
        final boolean optional;

        private Field(String label, Type type, String[] options, String lookupSql, boolean optional) {
            this.label = label;
            this.type = type;
            this.options = options;
            this.lookupSql = lookupSql;
            this.optional = optional;
        }

        public static Field text(String l) { return new Field(l, Type.TEXT, null, null, false); }
        public static Field password(String l) { return new Field(l, Type.PASSWORD, null, null, false); }
        public static Field number(String l) { return new Field(l, Type.NUMBER, null, null, false); }
        public static Field date(String l) { return new Field(l, Type.DATE, null, null, false); }
        public static Field time(String l) { return new Field(l, Type.TIME, null, null, false); }
        public static Field choice(String l, String... opts) { return new Field(l, Type.CHOICE, opts, null, false); }
        public static Field lookup(String l, String sql, boolean optional) {
            return new Field(l, Type.LOOKUP, null, sql, optional);
        }

        String labelText() {
            if (type == Type.DATE) return label + " (YYYY-MM-DD)";
            if (type == Type.TIME) return label + " (HH:MM, 24h)";
            return label;
        }
    }

    private final String selectSql, insertSql, deleteSql;
    private final int keyCols;
    private final Field[] fields;
    private final JComponent[] inputs;

    private final DefaultTableModel model = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JTextField search = Theme.field();
    private final JLabel status = Theme.label(" ", Theme.SMALL, Theme.MUTED);
    private final JLabel count = Theme.label("", Theme.SMALL, Theme.MUTED);
    private final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private TableRowSorter<DefaultTableModel> sorter;

    private Function<Object[], String> validator = v -> null;
    private Function<Object[], String> deleteValidator = k -> null;
    private String cleanupSql;
    private Action onAdded;

    public CrudPanel(String selectSql, String insertSql, String deleteSql, int keyCols, Field... fields) {
        this.selectSql = selectSql;
        this.insertSql = insertSql;
        this.deleteSql = deleteSql;
        this.keyCols = keyCols;
        this.fields = fields;
        this.inputs = new JComponent[fields.length];

        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        if (insertSql != null) add(buildForm(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
        reload();
    }

    // ---------- configuration ----------
    public void setValidator(Function<Object[], String> v) { this.validator = v; }
    public void setDeleteValidator(Function<Object[], String> v) { this.deleteValidator = v; }
    public void withCleanup(String sql) { this.cleanupSql = sql; }
    public void setOnAdded(Action a) { this.onAdded = a; }

    public void addAction(String text, Color color, Action a) {
        Theme.RoundButton b = new Theme.RoundButton(text, color);
        b.setBorder(Theme.pad(9, 16, 9, 16));
        b.addActionListener(e -> {
            try {
                a.run();
                reload();
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
        });
        actions.add(b, 0);
        actions.revalidate();
    }

    /** Values of the selected row (all columns, including hidden ones), or null. */
    public Object[] selectedRow() {
        int r = table.getSelectedRow();
        if (r < 0) return null;
        int m = table.convertRowIndexToModel(r);
        Object[] out = new Object[model.getColumnCount()];
        for (int i = 0; i < out.length; i++) out[i] = model.getValueAt(m, i);
        return out;
    }

    // ---------- UI ----------
    private JComponent buildForm() {
        Theme.Card card = new Theme.Card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(Theme.label("Add new record", Theme.H2, Theme.TEXT), BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new Insets(4, 6, 4, 6);
        for (int i = 0; i < fields.length; i++) {
            inputs[i] = createInput(fields[i]);
            JPanel cell = new JPanel(new BorderLayout(0, 4));
            cell.setOpaque(false);
            cell.add(Theme.label(fields[i].labelText(), Theme.SMALL, Theme.MUTED), BorderLayout.NORTH);
            cell.add(inputs[i], BorderLayout.CENTER);
            g.gridx = i % 3;
            g.gridy = i / 3;
            grid.add(cell, g);
        }
        int cols = Math.min(3, fields.length);
        if (cols < 3) {
            g.gridx = cols;
            g.gridy = 0;
            g.weightx = 3 - cols;
            JPanel filler = new JPanel();
            filler.setOpaque(false);
            grid.add(filler, g);
        }
        card.add(grid, BorderLayout.CENTER);

        JPanel foot = new JPanel(new BorderLayout());
        foot.setOpaque(false);
        foot.add(status, BorderLayout.WEST);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        Theme.RoundButton clear = new Theme.RoundButton("Clear", Theme.MUTED);
        Theme.RoundButton add = new Theme.RoundButton("Add Record", Theme.PRIMARY);
        clear.addActionListener(e -> {
            clearInputs();
            setStatus(" ", false);
        });
        add.addActionListener(e -> doAdd());
        btns.add(clear);
        btns.add(add);
        foot.add(btns, BorderLayout.EAST);
        card.add(foot, BorderLayout.SOUTH);
        return card;
    }

    private JComponent buildTableCard() {
        Theme.Card card = new Theme.Card();
        card.setLayout(new BorderLayout(0, 12));

        search.setPreferredSize(new Dimension(260, 38));
        search.setToolTipText("Type to filter the table");
        Theme.onChange(search, this::applyFilter);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(Theme.label("Search:", Theme.BOLD, Theme.MUTED));
        left.add(search);
        left.add(count);

        actions.setOpaque(false);
        if (deleteSql != null) {
            Theme.RoundButton del = new Theme.RoundButton("Delete Selected", Theme.DANGER);
            del.setBorder(Theme.pad(9, 16, 9, 16));
            del.addActionListener(e -> doDelete());
            actions.add(del);
        }

        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setOpaque(false);
        bar.add(left, BorderLayout.WEST);
        bar.add(actions, BorderLayout.EAST);
        card.add(bar, BorderLayout.NORTH);

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        card.add(Theme.table(table), BorderLayout.CENTER);
        return card;
    }

    private JComponent createInput(Field f) {
        switch (f.type) {
            case PASSWORD:
                return Theme.password();
            case CHOICE: {
                JComboBox<String> cb = new JComboBox<>(f.options);
                Theme.styleCombo(cb);
                return cb;
            }
            case LOOKUP: {
                JComboBox<Item> cb = new JComboBox<>();
                Theme.styleCombo(cb);
                loadLookup(cb, f);
                return cb;
            }
            default:
                return Theme.field();
        }
    }

    @SuppressWarnings("unchecked")
    private void loadLookup(JComboBox<Item> cb, Field f) {
        try {
            cb.removeAllItems();
            if (f.optional) cb.addItem(new Item(null, "-- None --"));
            for (Object[] r : Db.query(f.lookupSql).rows) cb.addItem(new Item(r[0], String.valueOf(r[1])));
        } catch (SQLException e) {
            showError("Could not load options: " + e.getMessage());
        }
    }

    // ---------- data ----------
    public void reload() {
        try {
            Db.Table t = Db.query(selectSql);
            String[] heads = new String[t.columns.length];
            for (int i = 0; i < heads.length; i++) heads[i] = t.columns[i].replace('_', ' ');
            model.setDataVector(t.rows.toArray(new Object[0][]), heads);
            for (int i = 0; i < keyCols; i++) table.removeColumn(table.getColumnModel().getColumn(0));
            count.setText(t.rows.size() + " record(s)");
            for (int i = 0; i < fields.length; i++) {
                if (fields[i].type == Type.LOOKUP && inputs[i] != null) {
                    @SuppressWarnings("unchecked")
                    JComboBox<Item> cb = (JComboBox<Item>) inputs[i];
                    loadLookup(cb, fields[i]);
                }
            }
        } catch (SQLException e) {
            showError("Could not load data: " + e.getMessage());
        }
    }

    private void applyFilter() {
        String s = search.getText().trim();
        sorter.setRowFilter(s.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(s)));
    }

    private Object[] readValues() {
        Object[] v = new Object[fields.length];
        for (int i = 0; i < fields.length; i++) {
            Field f = fields[i];
            JComponent c = inputs[i];
            String name = f.label;
            switch (f.type) {
                case LOOKUP: {
                    Item it = (Item) ((JComboBox<?>) c).getSelectedItem();
                    if (it == null) throw new IllegalArgumentException("Select a value for " + name + ".");
                    v[i] = it.getId();
                    break;
                }
                case CHOICE:
                    v[i] = ((JComboBox<?>) c).getSelectedItem();
                    break;
                case PASSWORD: {
                    String p = new String(((JPasswordField) c).getPassword());
                    if (p.length() < 6) throw new IllegalArgumentException(name + " must be at least 6 characters.");
                    v[i] = PasswordUtil.hash(p);
                    break;
                }
                default: {
                    String s = ((JTextField) c).getText().trim();
                    if (s.isEmpty()) throw new IllegalArgumentException(name + " is required.");
                    try {
                        if (f.type == Type.NUMBER) v[i] = Integer.parseInt(s);
                        else if (f.type == Type.DATE) v[i] = Date.valueOf(s);
                        else if (f.type == Type.TIME) v[i] = Time.valueOf(s.length() == 5 ? s + ":00" : s);
                        else v[i] = s;
                    } catch (IllegalArgumentException ex) {
                        String hint = f.type == Type.NUMBER ? "a whole number"
                                : f.type == Type.DATE ? "a date like 2026-12-14" : "a time like 09:00";
                        throw new IllegalArgumentException(name + " must be " + hint + ".");
                    }
                }
            }
        }
        return v;
    }

    private void clearInputs() {
        for (JComponent c : inputs) {
            if (c instanceof JComboBox) {
                if (((JComboBox<?>) c).getItemCount() > 0) ((JComboBox<?>) c).setSelectedIndex(0);
            } else if (c instanceof JTextField) {
                ((JTextField) c).setText("");
            }
        }
    }

    private void doAdd() {
        try {
            Object[] v = readValues();
            String err = validator.apply(v);
            if (err != null) {
                setStatus(err, true);
                return;
            }
            Db.update(insertSql, v);
            clearInputs();
            if (onAdded != null) onAdded.run();
            reload();
            setStatus("Record added successfully.", false);
        } catch (IllegalArgumentException ex) {
            setStatus(ex.getMessage(), true);
        } catch (SQLIntegrityConstraintViolationException ex) {
            setStatus("That record already exists, or a related record is missing.", true);
        } catch (Exception ex) {
            setStatus(ex.getMessage(), true);
        }
    }

    private void doDelete() {
        Object[] row = selectedRow();
        if (row == null) {
            showError("Select a record in the table first.");
            return;
        }
        Object[] keys = Arrays.copyOf(row, keyCols);
        String err = deleteValidator.apply(keys);
        if (err != null) {
            showError(err);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Delete the selected record?", "Confirm delete",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        try {
            if (cleanupSql != null) Db.update(cleanupSql, keys);
            Db.update(deleteSql, keys);
            reload();
            setStatus("Record deleted.", false);
        } catch (SQLException ex) {
            showError("This record is still used by other data and cannot be deleted.");
        }
    }

    private void setStatus(String msg, boolean error) {
        status.setForeground(error ? Theme.DANGER : Theme.SUCCESS);
        status.setText(msg);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
