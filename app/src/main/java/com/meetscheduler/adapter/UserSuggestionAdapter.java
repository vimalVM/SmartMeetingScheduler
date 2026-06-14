package com.meetscheduler.adapter;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.meetscheduler.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom adapter for email autocomplete dropdown.
 * Shows user avatar initial, name, and email — like Gmail's compose autocomplete.
 */
public class UserSuggestionAdapter extends ArrayAdapter<UserSuggestionAdapter.UserSuggestion> {

    private final List<UserSuggestion> allSuggestions;
    private List<UserSuggestion> filteredSuggestions;
    private final LayoutInflater inflater;

    // Colors for avatar circles
    private static final int[] AVATAR_COLORS = {
            0xFF1E88E5, // Blue
            0xFF43A047, // Green
            0xFFE53935, // Red
            0xFF8E24AA, // Purple
            0xFFFB8C00, // Orange
            0xFF00ACC1, // Cyan
            0xFF3949AB, // Indigo
            0xFFD81B60, // Pink
    };

    public UserSuggestionAdapter(@NonNull Context context, @NonNull List<UserSuggestion> suggestions) {
        super(context, R.layout.item_autocomplete, suggestions);
        this.allSuggestions = new ArrayList<>(suggestions);
        this.filteredSuggestions = new ArrayList<>(suggestions);
        this.inflater = LayoutInflater.from(context);
    }

    public void updateSuggestions(List<UserSuggestion> newSuggestions) {
        allSuggestions.clear();
        allSuggestions.addAll(newSuggestions);
        filteredSuggestions.clear();
        filteredSuggestions.addAll(newSuggestions);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return filteredSuggestions.size();
    }

    @Nullable
    @Override
    public UserSuggestion getItem(int position) {
        return filteredSuggestions.get(position);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_autocomplete, parent, false);
        }

        UserSuggestion suggestion = filteredSuggestions.get(position);

        TextView tvAvatar = convertView.findViewById(R.id.tv_avatar);
        TextView tvName = convertView.findViewById(R.id.tv_user_name);
        TextView tvEmail = convertView.findViewById(R.id.tv_user_email);

        // Set avatar initial and color
        String initial = suggestion.name != null && !suggestion.name.isEmpty()
                ? suggestion.name.substring(0, 1).toUpperCase()
                : suggestion.email.substring(0, 1).toUpperCase();
        tvAvatar.setText(initial);

        // Set a consistent color based on the email
        int colorIndex = Math.abs(suggestion.email.hashCode()) % AVATAR_COLORS.length;
        GradientDrawable bg = (GradientDrawable) tvAvatar.getBackground().mutate();
        bg.setColor(AVATAR_COLORS[colorIndex]);

        // Set name and email
        tvName.setText(suggestion.name != null && !suggestion.name.isEmpty()
                ? suggestion.name : suggestion.email);
        tvEmail.setText(suggestion.email);

        return convertView;
    }

    @NonNull
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                FilterResults results = new FilterResults();
                List<UserSuggestion> filtered = new ArrayList<>();

                if (constraint == null || constraint.length() == 0) {
                    filtered.addAll(allSuggestions);
                } else {
                    String query = constraint.toString().toLowerCase().trim();
                    for (UserSuggestion s : allSuggestions) {
                        // Match against both name and email
                        if (s.email.toLowerCase().contains(query) ||
                                (s.name != null && s.name.toLowerCase().contains(query))) {
                            filtered.add(s);
                        }
                    }
                }

                results.values = filtered;
                results.count = filtered.size();
                return results;
            }

            @SuppressWarnings("unchecked")
            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                filteredSuggestions.clear();
                if (results.values != null) {
                    filteredSuggestions.addAll((List<UserSuggestion>) results.values);
                }
                if (filteredSuggestions.isEmpty()) {
                    notifyDataSetInvalidated();
                } else {
                    notifyDataSetChanged();
                }
            }

            @Override
            public CharSequence convertResultToString(Object resultValue) {
                // When user taps a suggestion, put the email in the text field
                return ((UserSuggestion) resultValue).email;
            }
        };
    }

    /**
     * Data class for a user suggestion.
     */
    public static class UserSuggestion {
        public final String uid;
        public final String name;
        public final String email;

        public UserSuggestion(String uid, String name, String email) {
            this.uid = uid;
            this.name = name;
            this.email = email;
        }
    }
}
