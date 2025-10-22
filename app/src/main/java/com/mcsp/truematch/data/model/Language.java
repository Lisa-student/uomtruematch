package com.mcsp.truematch.data.model;

public class Language {
    private String code;
    private String name;
    private boolean isSelected;

    public Language(String code, String name) {
        this.code = code;
        this.name = name;
        this.isSelected = false;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isSelected() {
        return isSelected;
    }

    public void setSelected(boolean selected) {
        isSelected = selected;
    }
}
