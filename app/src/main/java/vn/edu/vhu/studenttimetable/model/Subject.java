package vn.edu.vhu.studenttimetable.model;

import vn.edu.vhu.studenttimetable.R;

public class Subject {
    private String id;
    private String name;
    private String code;
    private int credits;
    private String lecturer;
    private String initials;
    private int colorIndex; // 0..5 for the 6 pastel themes
    private String iconCode; // "none" (mặc định không dùng icon) hoặc mã icon: "book", "laptop", "flask", ...

    public Subject(String id, String name, String code, int credits, String lecturer, String initials, int colorIndex) {
        this(id, name, code, credits, lecturer, initials, colorIndex, "none");
    }

    public Subject(String id, String name, String code, int credits, String lecturer, String initials, int colorIndex, String iconCode) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.credits = credits;
        this.lecturer = lecturer;
        this.initials = initials;
        this.colorIndex = colorIndex;
        this.iconCode = (iconCode != null && !iconCode.trim().isEmpty()) ? iconCode : "none";
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public int getCredits() {
        return credits;
    }

    public void setCredits(int credits) {
        this.credits = credits;
    }

    public String getLecturer() {
        return lecturer;
    }

    public void setLecturer(String lecturer) {
        this.lecturer = lecturer;
    }

    public String getInitials() {
        return initials;
    }

    public void setInitials(String initials) {
        this.initials = initials;
    }

    public int getColorIndex() {
        return colorIndex;
    }

    public void setColorIndex(int colorIndex) {
        this.colorIndex = colorIndex;
    }

    public String getIconCode() {
        return iconCode != null ? iconCode : "none";
    }

    public void setIconCode(String iconCode) {
        this.iconCode = iconCode;
    }

    public boolean hasIcon() {
        return iconCode != null && !iconCode.trim().isEmpty() && !"none".equalsIgnoreCase(iconCode);
    }

    public int getIconDrawableRes() {
        return getIconDrawableRes(this.iconCode);
    }

    public static int getIconDrawableRes(String code) {
        if (code == null || code.equalsIgnoreCase("none")) return R.drawable.ic_sub_book;
        switch (code.toLowerCase()) {
            // Biểu cảm
            case "happy": return R.drawable.ic_sub_happy;
            case "laugh": return R.drawable.ic_sub_laugh;
            case "love_face": return R.drawable.ic_sub_love_face;
            case "cool": return R.drawable.ic_sub_cool;
            case "sad": return R.drawable.ic_sub_sad;
            case "cry": return R.drawable.ic_sub_cry;
            case "angry": return R.drawable.ic_sub_angry;
            case "surprised": return R.drawable.ic_sub_surprised;
            case "sleepy": return R.drawable.ic_sub_sleepy;
            case "dizzy": return R.drawable.ic_sub_dizzy;
            // Con vật
            case "cat": return R.drawable.ic_sub_cat;
            case "bear": return R.drawable.ic_sub_bear;
            case "dog": return R.drawable.ic_sub_dog;
            case "rabbit": return R.drawable.ic_sub_rabbit;
            case "panda": return R.drawable.ic_sub_panda;
            case "fox": return R.drawable.ic_sub_fox;
            case "owl": return R.drawable.ic_sub_owl;
            case "dolphin": return R.drawable.ic_sub_dolphin;
            case "butterfly": return R.drawable.ic_sub_butterfly;
            case "unicorn": return R.drawable.ic_sub_unicorn;
            // Hoa lá & Thiên nhiên
            case "flower": return R.drawable.ic_sub_flower;
            case "sunflower": return R.drawable.ic_sub_sunflower;
            case "rose": return R.drawable.ic_sub_rose;
            case "clover": return R.drawable.ic_sub_clover;
            case "leaf": return R.drawable.ic_sub_leaf;
            case "rainbow": return R.drawable.ic_sub_rainbow;
            case "sun": return R.drawable.ic_sub_sun;
            case "moon": return R.drawable.ic_sub_moon;
            // Đồ vật & Học tập
            case "laptop": return R.drawable.ic_sub_laptop;
            case "flask": return R.drawable.ic_sub_flask;
            case "music": return R.drawable.ic_sub_music;
            case "palette": return R.drawable.ic_sub_palette;
            case "globe": return R.drawable.ic_sub_globe;
            case "abacus": return R.drawable.ic_sub_abacus;
            case "ball": return R.drawable.ic_sub_ball;
            case "star": return R.drawable.ic_sub_star;
            case "atom": return R.drawable.ic_sub_atom;
            case "dna": return R.drawable.ic_sub_dna;
            case "ruler": return R.drawable.ic_sub_ruler;
            case "pencil": return R.drawable.ic_sub_pencil;
            case "microscope": return R.drawable.ic_sub_microscope;
            case "graduation": return R.drawable.ic_sub_graduation;
            case "brain": return R.drawable.ic_sub_brain;
            case "chart": return R.drawable.ic_sub_chart;
            case "history": return R.drawable.ic_sub_history;
            case "rocket": return R.drawable.ic_sub_rocket;
            case "heart": return R.drawable.ic_sub_heart;
            case "coffee": return R.drawable.ic_sub_coffee;
            case "book":
            default:
                return R.drawable.ic_sub_book;
        }
    }

    public int getPastelColorRes() {
        int idx = Math.abs(colorIndex) % vn.edu.vhu.studenttimetable.data.TimetableRepository.PASTEL_BG_COLORS.length;
        return vn.edu.vhu.studenttimetable.data.TimetableRepository.PASTEL_BG_COLORS[idx];
    }

    public int getAccentColorRes() {
        int idx = Math.abs(colorIndex) % vn.edu.vhu.studenttimetable.data.TimetableRepository.ACCENT_COLORS.length;
        return vn.edu.vhu.studenttimetable.data.TimetableRepository.ACCENT_COLORS[idx];
    }

    public static String computeInitials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "MH";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            String w = parts[0].toUpperCase();
            return w.length() >= 2 ? w.substring(0, 2) : w;
        }
        String first = parts[0].substring(0, 1).toUpperCase();
        String second = parts[1].substring(0, 1).toUpperCase();
        return first + second;
    }
}
