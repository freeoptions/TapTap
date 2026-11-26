package local.urlcontroller;

import com.intellij.ui.ColoredTableCellRenderer;
import com.intellij.ui.SimpleTextAttributes;
import java.awt.BorderLayout;
import java.awt.Component;
import java.util.BitSet;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

/** Keeps the native popup row and narrows its search-match styling to the literal keyword spans. */
final class MultiKeywordResultRenderer implements TableCellRenderer {
    private final TableCellRenderer delegate;
    private final Pattern[] patterns;

    private MultiKeywordResultRenderer(TableCellRenderer delegate, Pattern[] patterns) {
        this.delegate = delegate;
        this.patterns = patterns;
    }

    static void install(TableColumn column, Supplier<Pattern[]> currentPatterns) {
        // IDEA assigns a new renderer at the start of each preview search.
        column.addPropertyChangeListener(event -> {
            if (!"cellRenderer".equals(event.getPropertyName())) return;
            Pattern[] patterns = currentPatterns.get();
            if (patterns != null && event.getNewValue() instanceof TableCellRenderer nativeRenderer
                    && !(nativeRenderer instanceof MultiKeywordResultRenderer)) {
                column.setCellRenderer(new MultiKeywordResultRenderer(nativeRenderer, patterns));
            }
        });
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                   boolean focus, int row, int column) {
        Component component = delegate.getTableCellRendererComponent(table, value, selected, focus, row, column);
        if (component instanceof JPanel panel && panel.getLayout() instanceof BorderLayout layout
                && layout.getLayoutComponent(BorderLayout.CENTER) instanceof ColoredTableCellRenderer code) {
            CharSequence text = code.getCharSequence(false);
            BitSet matches = new BitSet(text.length());
            for (Pattern pattern : patterns) {
                Matcher matcher = pattern.matcher(text);
                for (int start = 0; matcher.find(start); start = matcher.start() + 1) {
                    matches.set(matcher.start(), matcher.end());
                }
            }
            var fragments = code.iterator();
            while (fragments.hasNext()) {
                fragments.next();
                SimpleTextAttributes highlighted = fragments.getTextAttributes();
                if ((highlighted.getStyle() & SimpleTextAttributes.STYLE_SEARCH_MATCH) == 0) continue;
                SimpleTextAttributes plain = new SimpleTextAttributes(highlighted.getBgColor(),
                        highlighted.getFgColor(), highlighted.getWaveColor(),
                        highlighted.getStyle() & ~SimpleTextAttributes.STYLE_SEARCH_MATCH);
                int end = fragments.getEndOffset();
                for (int start = fragments.getOffset(); start < end; ) {
                    boolean match = matches.get(start);
                    int next = match ? matches.nextClearBit(start) : matches.nextSetBit(start);
                    int boundary = next < 0 ? end : Math.min(end, next);
                    start = fragments.split(boundary - start, match ? highlighted : plain);
                }
            }
        }
        return component;
    }
}
