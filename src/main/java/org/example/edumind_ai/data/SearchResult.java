package org.example.edumind_ai.data;

public class SearchResult {
    private int    id;
    private String title;
    private String subtitle;
    private String type;   // "course" or "note"
    private String icon;

    public SearchResult(int id, String title, String subtitle, String type, String icon) {
        this.id = id; this.title = title; this.subtitle = subtitle;
        this.type = type; this.icon = icon;
    }

    public int    getId()       { return id; }
    public String getTitle()    { return title; }
    public String getSubtitle() { return subtitle != null ? subtitle : ""; }
    public String getType()     { return type; }
    public String getIcon()     { return icon; }
}
