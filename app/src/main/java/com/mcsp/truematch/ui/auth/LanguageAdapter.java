package com.mcsp.truematch.ui.auth;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.Language;

import java.util.ArrayList;
import java.util.List;

public class LanguageAdapter extends RecyclerView.Adapter<LanguageAdapter.LanguageViewHolder> {

    private final List<Language> languages;
    private final List<Language> languagesFiltered;

    public LanguageAdapter(List<Language> languages) {
        this.languages = languages;
        this.languagesFiltered = new ArrayList<>(languages);
    }

    @NonNull
    @Override
    public LanguageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_language_checkbox, parent, false);
        return new LanguageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LanguageViewHolder holder, int position) {
        Language language = languagesFiltered.get(position);
        holder.bind(language);
    }

    @Override
    public int getItemCount() {
        return languagesFiltered.size();
    }

    public List<Language> getSelectedLanguages() {
        List<Language> selected = new ArrayList<>();
        for (Language language : languages) {
            if (language.isSelected()) {
                selected.add(language);
            }
        }
        return selected;
    }

    public void filter(String query) {
        languagesFiltered.clear();

        if (query == null || query.trim().isEmpty()) {
            languagesFiltered.addAll(languages);
        } else {
            String lowerCaseQuery = query.toLowerCase().trim();
            for (Language language : languages) {
                if (language.getName().toLowerCase().contains(lowerCaseQuery)) {
                    languagesFiltered.add(language);
                }
            }
        }

        notifyDataSetChanged();
    }

    static class LanguageViewHolder extends RecyclerView.ViewHolder {
        private final CheckBox checkBox;
        private Language currentLanguage;

        public LanguageViewHolder(@NonNull View itemView) {
            super(itemView);
            checkBox = itemView.findViewById(R.id.checkboxLanguage);

            // Handle checkbox clicks
            checkBox.setOnClickListener(v -> {
                if (currentLanguage != null) {
                    currentLanguage.setSelected(checkBox.isChecked());
                }
            });

            // Handle item clicks
            itemView.setOnClickListener(v -> {
                if (currentLanguage != null) {
                    currentLanguage.setSelected(!currentLanguage.isSelected());
                    checkBox.setChecked(currentLanguage.isSelected());
                }
            });
        }

        public void bind(Language language) {
            currentLanguage = language;
            checkBox.setText(language.getName());
            checkBox.setChecked(language.isSelected());
        }
    }
}
