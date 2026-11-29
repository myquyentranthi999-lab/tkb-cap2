package vn.edu.vhu.studenttimetable.data;

import java.util.Locale;

/**
 * Danh mục 14 môn học & hoạt động giáo dục chuẩn Chương trình GDPT 2018 bậc THCS (Lớp 6 - 9).
 * Mỗi môn có MÀU SẮC CỐ ĐỊNH RIÊNG (0..11) không trùng lặp lộn xộn.
 */
public class THCSPresets {

    public static class SubjectPreset {
        public final String name;
        public final String code;
        public final int periodsPerWeek;
        public final int fixedColorIndex; // 0..11 fixed per subject
        public final String iconCode;
        public final String defaultNote;

        public SubjectPreset(String name, String code, int periodsPerWeek, int fixedColorIndex, String iconCode, String defaultNote) {
            this.name = name;
            this.code = code;
            this.periodsPerWeek = periodsPerWeek;
            this.fixedColorIndex = fixedColorIndex;
            this.iconCode = iconCode;
            this.defaultNote = defaultNote;
        }
    }

    public static class PeriodSlot {
        public final String label;
        public final String shortLabel;
        public final String startTime;
        public final String endTime;

        public PeriodSlot(String label, String shortLabel, String startTime, String endTime) {
            this.label = label;
            this.shortLabel = shortLabel;
            this.startTime = startTime;
            this.endTime = endTime;
        }
    }

    // 12 bảng màu cố định riêng biệt cho từng môn học THCS:
    // 0: Blue (Toán), 1: Green (KHTN), 2: Orange (Công nghệ), 3: Purple (Âm nhạc),
    // 4: Pink (Ngữ văn), 5: Teal (Tiếng Anh), 6: Indigo (Học thêm/Tự ôn), 7: Amber (HĐTN),
    // 8: Lime (GD Thể chất), 9: Cyan (Tin học), 10: Fuchsia (Mỹ thuật), 11: Rose (Lịch sử & Địa lý / GDCD)
    public static final SubjectPreset[] SUBJECTS = new SubjectPreset[]{
            new SubjectPreset("Toán", "TOAN", 4, 0, "abacus", "Mang sách giáo khoa, vở bài tập, thước kẻ và compa."),
            new SubjectPreset("Ngữ văn", "VAN", 4, 4, "book", "Soạn bài trước ở nhà và mang vở ghi bài."),
            new SubjectPreset("Ngoại ngữ (Tiếng Anh)", "ANH", 3, 5, "globe", "Ôn từ vựng mới và luyện nghe trước khi đến lớp."),
            new SubjectPreset("Khoa học tự nhiên", "KHTN", 4, 1, "flask", "Đọc trước bài thực hành Lý - Hóa - Sinh."),
            new SubjectPreset("Lịch sử và Địa lý", "LS-DL", 3, 7, "history", "Mang tập bản đồ và xem trước câu hỏi SGK."),
            new SubjectPreset("Giáo dục công dân", "GDCD", 1, 11, "heart", "Chuẩn bị tình huống thảo luận nhóm."),
            new SubjectPreset("Tin học", "TIN", 1, 9, "laptop", "Học tại phòng máy vi tính."),
            new SubjectPreset("Công nghệ", "CN", 1, 2, "rocket", "Chuẩn bị dụng cụ thực hành theo nhóm."),
            new SubjectPreset("Giáo dục thể chất", "GDTC", 2, 8, "ball", "Mặc đồng phục thể dục và mang giày thể thao."),
            new SubjectPreset("Nghệ thuật (Âm nhạc)", "NHAC", 1, 3, "music", "Ôn bài hát và nhạc cụ cơ bản."),
            new SubjectPreset("Nghệ thuật (Mỹ thuật)", "MT", 1, 10, "palette", "Mang giấy vẽ, bút chì màu và tẩy."),
            new SubjectPreset("Hoạt động trải nghiệm, HN", "HDTN", 3, 7, "star", "Sinh hoạt dưới cờ / Sinh hoạt lớp / Hướng nghiệp."),
            new SubjectPreset("Giáo dục địa phương", "GDDP", 1, 5, "leaf", "Tìm hiểu văn hóa - lịch sử địa phương."),
            new SubjectPreset("Học thêm / Tự ôn", "ONTAP", 2, 6, "pencil", "Làm bài tập về nhà và ôn kiểm tra.")
    };

    public static final String[] FIXED_COLOR_NAMES = new String[]{
            "Xanh Dương (Toán)",
            "Xanh Lá Ngọc (KHTN)",
            "Cam Tươi (Công nghệ)",
            "Tím Violet (Âm nhạc)",
            "Hồng Đào (Ngữ văn)",
            "Xanh Cổ Vịt (Ngoại ngữ / Địa phương)",
            "Xanh Chàm (Ôn tập / Học thêm)",
            "Vàng Hổ Phách (Sử-Địa / HĐTN)",
            "Xanh Lá Mạ (GD Thể chất)",
            "Xanh Lam (Tin học)",
            "Tím Hồng (Mỹ thuật)",
            "Đỏ San Hô (GDCD)"
    };

    public static final PeriodSlot[] PERIOD_SLOTS = new PeriodSlot[]{
            new PeriodSlot("Sáng • Tiết 1 (07:00 – 07:45)", "☀️ Sáng T1", "07:00", "07:45"),
            new PeriodSlot("Sáng • Tiết 2 (07:50 – 08:35)", "☀️ Sáng T2", "07:50", "08:35"),
            new PeriodSlot("Sáng • Tiết 3 (08:50 – 09:35)", "☀️ Sáng T3", "08:50", "09:35"),
            new PeriodSlot("Sáng • Tiết 4 (09:40 – 10:25)", "☀️ Sáng T4", "09:40", "10:25"),
            new PeriodSlot("Sáng • Tiết 5 (10:30 – 11:15)", "☀️ Sáng T5", "10:30", "11:15"),
            new PeriodSlot("Chiều • Tiết 1 (13:30 – 14:15)", "🌤️ Chiều T1", "13:30", "14:15"),
            new PeriodSlot("Chiều • Tiết 2 (14:20 – 15:05)", "🌤️ Chiều T2", "14:20", "15:05"),
            new PeriodSlot("Chiều • Tiết 3 (15:20 – 16:05)", "🌤️ Chiều T3", "15:20", "16:05"),
            new PeriodSlot("Chiều • Tiết 4 (16:10 – 16:55)", "🌤️ Chiều T4", "16:10", "16:55"),
            new PeriodSlot("Tối • Ca học (18:00 – 19:30)", "🌙 Ca tối", "18:00", "19:30")
    };

    public static SubjectPreset findByName(String name) {
        if (name == null) return null;
        String clean = name.trim().toLowerCase(Locale.ROOT);
        for (SubjectPreset p : SUBJECTS) {
            if (p.name.toLowerCase(Locale.ROOT).equals(clean)) return p;
        }
        // Khớp thông minh theo từ khóa môn học cấp 2
        if (clean.contains("toán") || clean.contains("đại số") || clean.contains("hình học")) return SUBJECTS[0];
        if (clean.contains("văn") || clean.contains("tiếng việt")) return SUBJECTS[1];
        if (clean.contains("anh") || clean.contains("ngoại ngữ")) return SUBJECTS[2];
        if (clean.contains("khtn") || clean.contains("khoa học") || clean.contains("vật lý") || clean.contains("hóa") || clean.contains("sinh học")) return SUBJECTS[3];
        if (clean.contains("sử") || clean.contains("địa")) return SUBJECTS[4];
        if (clean.contains("công dân") || clean.contains("gdcd")) return SUBJECTS[5];
        if (clean.contains("tin")) return SUBJECTS[6];
        if (clean.contains("công nghệ")) return SUBJECTS[7];
        if (clean.contains("thể chất") || clean.contains("thể dục")) return SUBJECTS[8];
        if (clean.contains("âm nhạc") || clean.contains("nhạc")) return SUBJECTS[9];
        if (clean.contains("mỹ thuật") || clean.contains("vẽ")) return SUBJECTS[10];
        if (clean.contains("trải nghiệm") || clean.contains("chào cờ") || clean.contains("sinh hoạt")) return SUBJECTS[11];
        if (clean.contains("địa phương")) return SUBJECTS[12];
        if (clean.contains("ôn") || clean.contains("học thêm") || clean.contains("bồi dưỡng")) return SUBJECTS[13];
        return null;
    }

    /**
     * Trả về chỉ số màu cố định (0..11) cho bất kỳ tên môn học nào.
     * Cùng một môn học luôn có đúng một màu cố định duy nhất.
     */
    public static int resolveFixedColorIndex(String subjectName) {
        SubjectPreset p = findByName(subjectName);
        if (p != null) return p.fixedColorIndex;
        if (subjectName == null || subjectName.trim().isEmpty()) return 0;
        return Math.abs(subjectName.trim().toLowerCase(Locale.ROOT).hashCode()) % 12;
    }
}
