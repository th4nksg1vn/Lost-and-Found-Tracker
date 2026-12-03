package lostfound.ui;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import lostfound.enums.ItemStatus;
import lostfound.enums.SortField;
import lostfound.model.Item;
import lostfound.model.LostReport;
import lostfound.model.Student;
import lostfound.service.Tracker;

/** The Browse screen's search, sort and filter rules. No JavaFX in here, so it can be tested on its own. */
public final class ItemFilter {

    public enum TypeFilter {
        ALL("All items"), LOST("Lost reports"), FOUND("Found items");

        private final String label;

        TypeFilter(String label) { this.label = label; }

        @Override
        public String toString() { return label; }
    }

    private ItemFilter() { }

    /**
     * @param keyword     null or blank means no keyword search
     * @param sort        null means by ID
     * @param type        null means all
     * @param status      null means any status
     * @param onlyStudent if not null, only lost reports filed by this student
     */
    public static List<Item> apply(Tracker tracker, String keyword, SortField sort, TypeFilter type,
                                   ItemStatus status, Student onlyStudent) {
        List<Item> sorted = tracker.sortBy(sort == null ? SortField.ITEM_ID : sort);

        Set<Item> hits = null;
        if (keyword != null && !keyword.isBlank()) {
            hits = new HashSet<>(tracker.search(keyword));
        }

        List<Item> result = new ArrayList<>();
        for (Item item : sorted) {
            boolean isLost = item instanceof LostReport;
            if (hits != null && !hits.contains(item)) continue;
            if (type == TypeFilter.LOST && !isLost) continue;
            if (type == TypeFilter.FOUND && isLost) continue;
            if (status != null && item.getStatus() != status) continue;
            if (onlyStudent != null && !(isLost && ((LostReport) item).getStudent().equals(onlyStudent))) continue;
            result.add(item);
        }
        return result;
    }
}
