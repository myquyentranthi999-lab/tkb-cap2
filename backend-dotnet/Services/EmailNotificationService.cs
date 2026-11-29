using System.Net;
using System.Net.Mail;
using System.Text;
using System.Text.Json;

namespace StudentTimetable.Api.Services;

/// <summary>
/// Gửi email thông báo tự động:
/// 1. Ưu tiên gửi qua Brevo HTTPS API (cổng 443 — 100% không bị Render Free chặn, miễn phí 300 email/ngày):
///    - BREVO_API_KEY: API Key tạo miễn phí trên app.brevo.com
///    - SMTP_EMAIL: Địa chỉ Gmail người gửi (VD: myquyentranthi999@gmail.com)
/// 2. Fallback qua Gmail SMTP (khi chạy trên máy cục bộ hoặc VPS không chặn cổng 587).
/// </summary>
public class EmailNotificationService
{
    private static readonly HttpClient Http = new() { Timeout = TimeSpan.FromSeconds(15) };

    private readonly string _webhookUrl;
    private readonly string _brevoApiKey;
    private readonly string _senderEmail;
    private readonly string _smtpPassword;
    private readonly string _smtpHost;
    private readonly int _smtpPort;

    public EmailNotificationService(IConfiguration config)
    {
        _webhookUrl = (Environment.GetEnvironmentVariable("EMAIL_WEBHOOK_URL") ?? config["Email:WebhookUrl"] ?? "").Trim();
        _brevoApiKey = (Environment.GetEnvironmentVariable("BREVO_API_KEY") ?? config["Email:BrevoApiKey"] ?? "").Trim();
        _senderEmail = (Environment.GetEnvironmentVariable("SMTP_EMAIL") ?? config["Email:SmtpEmail"] ?? "").Trim();
        _smtpPassword = (Environment.GetEnvironmentVariable("SMTP_APP_PASSWORD") ?? config["Email:SmtpAppPassword"] ?? "").Replace(" ", "").Trim();
        _smtpHost = (Environment.GetEnvironmentVariable("SMTP_HOST") ?? config["Email:SmtpHost"] ?? "smtp.gmail.com").Trim();
        var portStr = Environment.GetEnvironmentVariable("SMTP_PORT") ?? config["Email:SmtpPort"] ?? "587";
        _smtpPort = int.TryParse(portStr, out var p) ? p : 587;
    }

    public bool HasWebhook => !string.IsNullOrWhiteSpace(_webhookUrl);
    public bool HasBrevo => !string.IsNullOrWhiteSpace(_brevoApiKey) && !string.IsNullOrWhiteSpace(_senderEmail);
    public bool HasSmtp => !string.IsNullOrWhiteSpace(_senderEmail) && !string.IsNullOrWhiteSpace(_smtpPassword);
    public bool IsConfigured => HasWebhook || HasBrevo || HasSmtp;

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
            await SendHtmlEmailAsync(toEmail, fullName, subject, html);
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
            await SendHtmlEmailAsync(toEmail, fullName, subject, html);
        });
    }

    private async Task SendHtmlEmailAsync(string toEmail, string toName, string subject, string htmlBody)
    {
        if (HasWebhook)
        {
            await SendViaWebhookAsync(toEmail, subject, htmlBody);
            return;
        }

        if (HasBrevo)
        {
            await SendViaBrevoHttpsAsync(toEmail, toName, subject, htmlBody);
            return;
        }

        if (HasSmtp)
        {
            await SendViaSmtpAsync(toEmail, subject, htmlBody);
        }
    }

    private async Task SendViaWebhookAsync(string toEmail, string subject, string htmlBody)
    {
        try
        {
            var payload = new { to = toEmail, subject, html = htmlBody };
            using var content = new StringContent(JsonSerializer.Serialize(payload), Encoding.UTF8, "application/json");
            using var res = await Http.PostAsync(_webhookUrl, content);
            var body = await res.Content.ReadAsStringAsync();
            if (res.IsSuccessStatusCode)
            {
                Console.WriteLine($"[TKB Cấp 2 Email] Đã gửi thành công qua Google Script HTTPS tới {toEmail} ({subject})");
            }
            else
            {
                Console.WriteLine($"[TKB Cấp 2 Email LỖI Webhook {(int)res.StatusCode}] {body}");
            }
        }
        catch (Exception ex)
        {
            Console.WriteLine($"[TKB Cấp 2 Email LỖI Webhook] {ex.Message}");
        }
    }

    private async Task SendViaBrevoHttpsAsync(string toEmail, string toName, string subject, string htmlBody)
    {
        try
        {
            var payload = new
            {
                sender = new { name = "TKB Cấp 2", email = _senderEmail },
                to = new[] { new { email = toEmail, name = string.IsNullOrWhiteSpace(toName) ? toEmail : toName } },
                subject,
                htmlContent = htmlBody
            };

            using var req = new HttpRequestMessage(HttpMethod.Post, "https://api.brevo.com/v3/smtp/email");
            req.Headers.Add("api-key", _brevoApiKey);
            req.Headers.Add("accept", "application/json");
            req.Content = new StringContent(JsonSerializer.Serialize(payload), Encoding.UTF8, "application/json");

            using var res = await Http.SendAsync(req);
            var body = await res.Content.ReadAsStringAsync();
            if (res.IsSuccessStatusCode)
            {
                Console.WriteLine($"[TKB Cấp 2 Email] Đã gửi thành công qua Brevo HTTPS tới {toEmail} ({subject})");
            }
            else
            {
                Console.WriteLine($"[TKB Cấp 2 Email LỖI Brevo {(int)res.StatusCode}] {body}");
            }
        }
        catch (Exception ex)
        {
            Console.WriteLine($"[TKB Cấp 2 Email LỖI Brevo] {ex.Message}");
        }
    }

    private async Task SendViaSmtpAsync(string toEmail, string subject, string htmlBody)
    {
        try
        {
            using var message = new MailMessage
            {
                From = new MailAddress(_senderEmail, "TKB Cấp 2"),
                Subject = subject,
                Body = htmlBody,
                IsBodyHtml = true
            };
            message.To.Add(toEmail);

            using var client = new SmtpClient(_smtpHost, _smtpPort)
            {
                Credentials = new NetworkCredential(_senderEmail, _smtpPassword),
                EnableSsl = true,
                Timeout = 15000
            };

            await client.SendMailAsync(message);
            Console.WriteLine($"[TKB Cấp 2 Email] Đã gửi email thông báo tới {toEmail} ({subject})");
        }
        catch (Exception ex)
        {
            var inner = ex.InnerException != null ? $" -> {ex.InnerException.Message}" : "";
            Console.WriteLine($"[TKB Cấp 2 Email LỖI SMTP] Không gửi được tới {toEmail}: {ex.Message}{inner}");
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
