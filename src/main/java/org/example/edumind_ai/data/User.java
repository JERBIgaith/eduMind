package org.example.edumind_ai.data;

public class User {
    private int    id;
    private String name;
    private String avatar;
    private String theme; // "light" or "dark"

    public User() {}
    public User(int id, String name, String avatar, String theme) {
        this.id = id; this.name = name; this.avatar = avatar; this.theme = theme;
    }

    public int    getId()     { return id; }
    public void   setId(int id) { this.id = id; }
    public String getName()   { return name; }
    public void   setName(String name) { this.name = name; }
    public String getAvatar() { return avatar != null ? avatar : "🎓"; }
    public void   setAvatar(String avatar) { this.avatar = avatar; }
    public String getTheme()  { return theme != null ? theme : "light"; }
    public void   setTheme(String theme) { this.theme = theme; }

    @Override public String toString() { return getAvatar() + " " + name; }
}
