package com.bobis.gymlocator.ui.main;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.data.model.Gym;
import com.bobis.gymlocator.util.PriceFormatter;

import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.infowindow.InfoWindow;

import java.util.Calendar;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GymMarkerInfoWindow extends InfoWindow {

    public interface Listener {
        void onDirections(@NonNull Gym gym);
        void onDetails(@NonNull Gym gym);
    }

    private static final Pattern HOURS_RE =
            Pattern.compile("(\\d{1,2})\\s*(am|pm)?\\s*[-–]\\s*(\\d{1,2})\\s*(am|pm)?",
                    Pattern.CASE_INSENSITIVE);

    private static final String[] DAY_KEYS =
            {"sun", "mon", "tue", "wed", "thu", "fri", "sat"};

    @Nullable private Gym gym;
    private final Listener listener;

    public GymMarkerInfoWindow(@NonNull MapView mapView, @NonNull Listener listener) {
        super(R.layout.marker_info_window, mapView);
        this.listener = listener;
    }

    public void setGym(@NonNull Gym gym) {
        this.gym = gym;
    }

    @Override
    public void onOpen(Object item) {
        if (gym == null || mView == null) return;

        TextView name = mView.findViewById(R.id.bubbleName);
        TextView address = mView.findViewById(R.id.bubbleAddress);
        TextView rating = mView.findViewById(R.id.bubbleRating);
        TextView reviewCount = mView.findViewById(R.id.bubbleReviewCount);
        TextView daily = mView.findViewById(R.id.bubbleDailyFee);
        TextView statusText = mView.findViewById(R.id.bubbleStatusText);
        View statusDot = mView.findViewById(R.id.bubbleStatusDot);

        name.setText(gym.getName() == null ? "" : gym.getName());
        address.setText(gym.getAddress() == null ? "" : gym.getAddress());
        rating.setText(String.format(Locale.US, "%.1f", gym.getRating()));
        reviewCount.setText("(" + gym.getReviewCount() + ")");
        daily.setText(PriceFormatter.peso(gym.getDailyFee()) + " / day");

        StatusInfo status = computeStatus(gym.getHours());
        statusText.setText(status.label);
        statusDot.setBackgroundResource(status.open
                ? R.drawable.bg_status_dot_open
                : R.drawable.bg_status_dot_closed);

        mView.findViewById(R.id.bubbleDirections).setOnClickListener(v -> {
            close();
            if (gym != null) listener.onDirections(gym);
        });
        mView.findViewById(R.id.bubbleDetails).setOnClickListener(v -> {
            close();
            if (gym != null) listener.onDetails(gym);
        });
    }

    @Override
    public void onClose() {
    }

    private static StatusInfo computeStatus(@Nullable Map<String, String> hours) {
        if (hours == null || hours.isEmpty()) {
            return new StatusInfo(false, "Hours not set");
        }
        Calendar c = Calendar.getInstance();
        int dow = c.get(Calendar.DAY_OF_WEEK);
        String key = DAY_KEYS[dow - 1];
        String range = hours.get(key);
        if (range == null || range.trim().isEmpty()) {
            return new StatusInfo(false, "Closed today");
        }

        int[] parsed = parseHours(range);
        if (parsed == null) {
            return new StatusInfo(true, "Today · " + range);
        }
        int openH = parsed[0];
        int closeH = parsed[1];
        int nowMinutes = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        int openMinutes = openH * 60;
        int closeMinutes = closeH * 60;
        boolean open;
        if (closeMinutes <= openMinutes) {
            open = nowMinutes >= openMinutes || nowMinutes < closeMinutes;
        } else {
            open = nowMinutes >= openMinutes && nowMinutes < closeMinutes;
        }
        String prefix = open ? "Open now · " : "Closed · opens ";
        if (!open && nowMinutes < openMinutes) {
            return new StatusInfo(false, prefix + range);
        }
        return new StatusInfo(open, (open ? "Open · " : "Closed · ") + range);
    }

    @Nullable
    private static int[] parseHours(@NonNull String range) {
        Matcher m = HOURS_RE.matcher(range.trim());
        if (!m.find()) return null;
        int openH = toHour24(m.group(1), m.group(2));
        int closeH = toHour24(m.group(3), m.group(4));
        if (openH < 0 || closeH < 0) return null;
        return new int[]{openH, closeH};
    }

    private static int toHour24(@Nullable String hourStr, @Nullable String meridiem) {
        if (hourStr == null) return -1;
        try {
            int h = Integer.parseInt(hourStr);
            if (h < 0 || h > 24) return -1;
            if (meridiem == null) return h;
            String mer = meridiem.toLowerCase(Locale.US);
            if ("pm".equals(mer)) return (h % 12) + 12;
            return h % 12;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static class StatusInfo {
        final boolean open;
        final String label;
        StatusInfo(boolean open, String label) {
            this.open = open;
            this.label = label;
        }
    }
}
