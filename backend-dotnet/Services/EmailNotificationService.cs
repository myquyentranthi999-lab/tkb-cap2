using System.Net;
using System.Net.Mail;

namespace StudentTimetable.Api.Services;

/// <summary>
/// Gửi email thông báo tự động qua Gmail SMTP (miễn phí 100%, gửi được tới mọi hộp thư).
/// Cấu hình trên Render Environment Variables:
///   - SMTP_EMAIL: địa chỉ Gmail dùng để gửi đi (VD: yourname@gmail.com)
///   - SMTP_APP_PASSWORD: Mật khẩu ứng dụng 16 ký tự của Google (App Password)
/// </summary>
public class EmailNotificationService
{
    private readonly string _smtpEmail;
    private readonly string _smtpPassword;
    private readonly string _smtpHost;
    private readonly int _smtpPort;

    public EmailNotificationService(IConfiguration config)
    {
        _smtpEmail = (Environment.GetEnvironmentVariable("SMTP_EMAIL") ?? config["Email:SmtpEmail"] ?? "").Trim();
        _smtpPassword = (Environment.GetEnvironmentVariable("SMTP_APP_PASSWORD") ?? config["Email:SmtpAppPassword"] ?? "").Replace(" ", "").Trim();
        _smtpHost = (Environment.GetEnvironmentVariable("SMTP_HOST") ?? config["Email:SmtpHost"] ?? "smtp.gmail.com").Trim();
        var portStr = Environment.GetEnvironmentVariable("SMTP_PORT") ?? config["Email:SmtpPort"] ?? "587";
        _smtpPort = int.TryParse(portStr, out var p) ? p : 587;
    }

    public bool IsConfigured => !string.IsNullOrWhiteSpace(_smtpEmail) && !string.IsNullOrWhiteSpace(_smtpPassword);

    public void SendRegisterNotificationInBackground(string toEmail, string fullName)
    {
        if (!IsConfigured || string.IsNullOrWhiteSpace(toEmail)) return;
        _ = Task.Run(async () =>
        {
            var vnTime = GetVietnamTimeString();
            var subject = "🎉 Chào mừng đến với TKB Cấp 2 — Đăng ký tài khoản thành công!";
            var html = BuildEmailHtml(
                badgeText: "ĐĂNG KÝ THÀNH CÔNG",
                badgeColor: "#0D9468",
                heading: $"Chào mừng {WebUtility.HtmlEncode(fullName)}!",
                bodyHtml: $@"
                    <p>Tài khoản <strong>TKB Cấp 2</strong> của bạn đã được tạo thành công và đồng bộ lên đám mây.</p>
                    <div style='background:#F4F7FC;border-radius:12px;padding:14px 16px;margin:16px 0;font-size:14px;'>
                        <div><strong>Họ và tên:</strong> {WebUtility.HtmlEncode(fullName)}</div>
                        <div style='margin-top:6px;'><strong>Email:</strong> {WebUtility.HtmlEncode(toEmail)}</div>
                        <div style='margin-top:6px;'><strong>Thời gian:</strong> {vnTime} (GMT+7)</div>
                    </div>
                    <p>Bạn có thể sử dụng tài khoản này trên cả <strong>điện thoại Android</strong> lẫn <strong>iPhone (iOS)</strong>, toàn bộ lịch học sẽ tự động đồng bộ giữa các thiết bị.</p>"
            );
            await SendHtmlEmailAsync(toEmail, subject, html);
        });
    }

    public void SendLoginNotificationInBackground(string toEmail, string fullName)
    {
        if (!IsConfigured || string.IsNullOrWhiteSpace(toEmail)) return;
        _ = Task.Run(async () =>
        {
            var vnTime = GetVietnamTimeString();
            var subject = "🔐 Thông báo đăng nhập mới — Ứng dụng TKB Cấp 2";
            var html = BuildEmailHtml(
                badgeText: "THÔNG BÁO ĐĂNG NHẬP",
                badgeColor: "#1D6FE8",
                heading: $"Xin chào {WebUtility.HtmlEncode(fullName)}!",
                bodyHtml: $@"
                    <p>Tài khoản <strong>TKB Cấp 2</strong> của bạn vừa được đăng nhập thành công.</p>
                    <div style='background:#F4F7FC;border-radius:12px;padding:14px 16px;margin:16px 0;font-size:14px;'>
                        <div><strong>Tài khoản:</strong> {WebUtility.HtmlEncode(toEmail)}</div>
                        <div style='margin-top:6px;'><strong>Thời gian đăng nhập:</strong> {vnTime} (GMT+7)</div>
                    </div>
                    <p style='color:#5F6D82;font-size:13px;'>Nếu đây chính là bạn, bạn không cần làm gì thêm. Chúc bạn có một ngày học tập hiệu quả!</p>"
            );
            await SendHtmlEmailAsync(toEmail, subject, html);
        });
    }

    private async Task SendHtmlEmailAsync(string toEmail, string subject, string htmlBody)
    {
        try
        {
            using var message = new MailMessage
            {
                From = new MailAddress(_smtpEmail, "TKB Cấp 2"),
                Subject = subject,
                Body = htmlBody,
                IsBodyHtml = true
            };
            message.To.Add(toEmail);

            using var client = new SmtpClient(_smtpHost, _smtpPort)
            {
                Credentials = new NetworkCredential(_smtpEmail, _smtpPassword),
                EnableSsl = true,
                Timeout = 15000
            };

            await client.SendMailAsync(message);
            Console.WriteLine($"[TKB Cấp 2 Email] Đã gửi email thông báo tới {toEmail} ({subject})");
        }
        catch (Exception ex)
        {
            Console.WriteLine($"[TKB Cấp 2 Email LỖI] Không gửi được email tới {toEmail}: {ex.Message}");
        }
    }

    private static string GetVietnamTimeString()
    {
        var vnNow = DateTime.UtcNow.AddHours(7);
        return vnNow.ToString("HH:mm:ss - dd/MM/yyyy");
    }

    private static string BuildEmailHtml(string badgeText, string badgeColor, string heading, string bodyHtml)
    {
        return $@"
<!DOCTYPE html>
<html lang='vi'>
<body style='margin:0;padding:24px;background:#F4F7FC;font-family:-apple-system,BlinkMacSystemFont,Segoe UI,Roboto,Arial,sans-serif;color:#1A2332;'>
  <div style='max-width:520px;margin:0 auto;background:#FFFFFF;border-radius:20px;overflow:hidden;border:1px solid #E5ECF6;'>
    <div style='background:linear-gradient(135deg,#1557C8,#2575FC);padding:24px;text-align:center;color:#FFFFFF;'>
      <div style='font-size:22px;font-weight:800;'>📅 TKB Cấp 2</div>
      <div style='font-size:13px;opacity:0.9;margin-top:4px;'>Ứng dụng Thời Khóa Biểu Học Sinh THCS</div>
    </div>
    <div style='padding:24px;line-height:1.6;'>
      <span style='display:inline-block;background:{badgeColor};color:#FFFFFF;font-size:11px;font-weight:800;padding:4px 10px;border-radius:99px;letter-spacing:0.4px;'>{badgeText}</span>
      <h2 style='margin:14px 0 10px;font-size:20px;color:#1A2332;'>{heading}</h2>
      {bodyHtml}
    </div>
    <div style='background:#F8FAFE;padding:14px 24px;text-align:center;font-size:12px;color:#5F6D82;border-top:1px solid #EDF2FA;'>
      Email tự động từ hệ thống TKB Cấp 2 • Không cần trả lời thư này.
    </div>
  </div>
</body>
</html>";
    }
}
