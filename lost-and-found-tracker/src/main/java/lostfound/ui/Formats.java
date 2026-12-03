package lostfound.ui;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import lostfound.enums.ClaimStatus;
import lostfound.enums.ItemCategory;
import lostfound.enums.ItemStatus;
import lostfound.enums.SortField;
import lostfound.model.FoundItem;
import lostfound.model.Item;
import lostfound.model.LostReport;
import lostfound.model.User;

/** Text for tables and detail panels. No JavaFX in here, so it can be tested on its own. */
public final class Formats {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    private Formats() { }

    public static String dateTime(LocalDateTime t) {
        return t == null ? "" : DATE_TIME.format(t);
    }

    public static String category(ItemCategory c) {
        return c == ItemCategory.ID_CARD ? "ID card" : words(c);
    }

    public static String status(ItemStatus s) {
        return words(s);
    }

    public static String claimStatus(ClaimStatus s) {
        return words(s);
    }

    public static String sortField(SortField f) {
        switch (f) {
            case CATEGORY: return "Sort by category";
            case DATE: return "Sort by date";
            case LOCATION: return "Sort by location";
            case COLOR: return "Sort by colour";
            default: return "Sort by ID";
        }
    }

    public static String kind(Item item) {
        return item instanceof LostReport ? "Lost" : "Found";
    }

    public static String person(User user) {
        return user.getName() + " (" + user.getId() + ")";
    }

    /** One short line, e.g. "#5 Keys (red) - car keys with blue fob". */
    public static String describe(Item item) {
        StringBuilder sb = new StringBuilder("#").append(item.getItemId()).append(' ').append(category(item.getCategory()));
        if (!item.getColor().isBlank()) {
            sb.append(" (").append(item.getColor()).append(')');
        }
        if (!item.getDescription().isBlank()) {
            sb.append(" - ").append(shortText(item.getDescription(), 40));
        }
        return sb.toString();
    }

    /** Several lines for a detail panel. */
    public static String details(Item item) {
        boolean lost = item instanceof LostReport;
        StringBuilder sb = new StringBuilder();
        line(sb, "ID", String.valueOf(item.getItemId()));
        line(sb, "Type", lost ? "Lost report" : "Found item");
        line(sb, "Category", category(item.getCategory()));
        line(sb, "Colour", orDash(item.getColor()));
        line(sb, "Description", orDash(item.getDescription()));
        line(sb, "Location", item.getLocation());
        line(sb, lost ? "Date lost" : "Date found", dateTime(item.getOccurredAt()));
        line(sb, "Status", status(item.getStatus()) + pairing(item));
        if (item.getHolderName() != null) line(sb, "Holder name", item.getHolderName());
        if (item.getIdNumber() != null) line(sb, "ID number", item.getIdNumber());
        if (item.getModel() != null) line(sb, "Model", item.getModel());
        if (lost) {
            line(sb, "Reported by", person(((LostReport) item).getStudent()));
        } else {
            line(sb, "Logged by", person(((FoundItem) item).getWorker()));
        }
        return sb.toString();
    }

    public static String shortText(String s, int max) {
        if (s == null) return "";
        String flat = s.trim().replaceAll("\\s+", " ");
        return flat.length() <= max ? flat : flat.substring(0, max - 1) + "…";
    }

    private static String pairing(Item item) {
        if (item instanceof LostReport && ((LostReport) item).isLinked()) {
            return " (paired with found item #" + ((LostReport) item).getMatchedFoundId() + ")";
        }
        if (item instanceof FoundItem && ((FoundItem) item).isLinked()) {
            return " (paired with lost report #" + ((FoundItem) item).getMatchedReportId() + ")";
        }
        return "";
    }

    private static void line(StringBuilder sb, String label, String value) {
        sb.append(label).append(": ").append(value).append('\n');
    }

    private static String orDash(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }

    private static String words(Enum<?> e) {
        String s = e.name().replace('_', ' ').toLowerCase(Locale.ENGLISH);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
