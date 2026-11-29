namespace StudentTimetable.Api.Models;

public class RegisterRequest
{
    public string Email { get; set; } = "";
    public string FullName { get; set; } = "";
    public string Password { get; set; } = "";
    public string ClassName { get; set; } = "Học sinh THCS";
}

public class LoginRequest
{
    public string Email { get; set; } = "";
    public string Password { get; set; } = "";
}

public class SubjectDto
{
    public string Id { get; set; } = "";
    public string Name { get; set; } = "";
    public string Code { get; set; } = "";
    public int Credits { get; set; } = 2;
    public string Lecturer { get; set; } = "";
    public string Initials { get; set; } = "MH";
    public int ColorIndex { get; set; } = 0;
    public string IconCode { get; set; } = "none";
}

public class ScheduleDto
{
    public string Id { get; set; } = "";
    public string SubjectId { get; set; } = "";
    public int DayOfWeek { get; set; } = 1;
    public string StartTime { get; set; } = "07:00";
    public string EndTime { get; set; } = "07:45";
    public string Room { get; set; } = "";
    public string Note { get; set; } = "";
    public int ReminderMinutes { get; set; } = 15;
    public string SessionType { get; set; } = "NORMAL";
}

public class NotificationDto
{
    public string Id { get; set; } = "";
    public string Title { get; set; } = "";
    public string Message { get; set; } = "";
    public string TimeAgo { get; set; } = "Vừa xong";
    public int Type { get; set; } = 0;
    public bool Unread { get; set; } = true;
    public string? ScheduleId { get; set; }
    public long SortOrder { get; set; } = 0;
}

public class SyncRequest
{
    public string Email { get; set; } = "";
    public string FullName { get; set; } = "";
    public string ClassName { get; set; } = "Học sinh THCS";
    public string AvatarBase64 { get; set; } = "";
    public string? Password { get; set; }
    public List<string> DeletedSubjectIds { get; set; } = new();
    public List<string> DeletedScheduleIds { get; set; } = new();
    public List<string> DeletedNotificationIds { get; set; } = new();
    public List<SubjectDto> Subjects { get; set; } = new();
    public List<ScheduleDto> Schedules { get; set; } = new();
    public List<NotificationDto> Notifications { get; set; } = new();
}

public class AccountDataResponse
{
    public bool Success { get; set; } = true;
    public string Message { get; set; } = "";
    public string Email { get; set; } = "";
    public string FullName { get; set; } = "";
    public string ClassName { get; set; } = "Học sinh THCS";
    public string AvatarBase64 { get; set; } = "";
    public List<SubjectDto> Subjects { get; set; } = new();
    public List<ScheduleDto> Schedules { get; set; } = new();
    public List<NotificationDto> Notifications { get; set; } = new();
}
