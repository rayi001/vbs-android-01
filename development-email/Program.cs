using System.Net;
using System.Net.Sockets;
using System.Text;
using System.Text.RegularExpressions;

var builder = WebApplication.CreateBuilder(args);
builder.WebHost.UseUrls("http://127.0.0.1:8025");
var inbox = Path.Combine(builder.Environment.ContentRootPath, "inbox");
Directory.CreateDirectory(inbox);
builder.Services.AddSingleton(new MailStore(inbox));
builder.Services.AddHostedService<DummySmtp>();
var app = builder.Build();

app.MapGet("/health", () => Results.Ok(new { mode = "local-capture", smtpPort = 2525 }));
app.MapGet("/api/messages", (MailStore store) => Results.Ok(store.List()));
app.MapGet("/", (MailStore store) => {
    var rows = string.Join("", store.List().Select(mail =>
        $"<li><a href='/messages/{mail.Id}'>{WebUtility.HtmlEncode(mail.Subject)}</a><p>{WebUtility.HtmlEncode(mail.To)} · {mail.ReceivedAt:u}</p></li>"));
    return Results.Content(Page("Dummy email inbox", "<p>Local capture only · SMTP 127.0.0.1:2525 · No messages leave this PC.</p>" +
        "<p><a href='/'>Refresh inbox</a></p><ul>" + (rows.Length > 0 ? rows : "<li>No messages captured yet.</li>") + "</ul>"), "text/html");
});
app.MapGet("/messages/{id}", (string id, MailStore store) => {
    var mail = store.Read(id);
    if (mail is null) return Results.NotFound();
    var html = "<p><a href='/'>Back to inbox</a> · <a href='/messages/" + id + "/raw'>Download EML</a></p>" +
        "<p>To: " + WebUtility.HtmlEncode(mail.To) + "</p>" +
        "<iframe title='Captured email' sandbox='allow-popups allow-popups-to-escape-sandbox' srcdoc='" +
        WebUtility.HtmlEncode("<base target='_blank'>" + mail.Body) + "'></iframe>";
    return Results.Content(Page(mail.Subject, html), "text/html");
});
app.MapGet("/messages/{id}/raw", (string id, MailStore store) => {
    var path = store.PathFor(id);
    return path is not null && File.Exists(path) ? Results.File(path, "message/rfc822", "captured-email.eml") : Results.NotFound();
});
app.Run();

static string Page(string title, string body) => "<!doctype html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>" +
    "<title>" + WebUtility.HtmlEncode(title) + "</title><style>body{background:#0f172a;color:#f8fafc;font:16px system-ui;max-width:1000px;margin:40px auto;padding:20px}" +
    "a{color:#a5b4fc}li{background:#1e293b;margin:12px 0;padding:18px;border-radius:12px;list-style:none}ul{padding:0}p{color:#94a3b8}" +
    "iframe{background:white;border:1px solid #334155;width:100%;min-height:650px;border-radius:12px}</style></head><body><h1>" +
    WebUtility.HtmlEncode(title) + "</h1>" + body + "</body></html>";

record CapturedMail(string Id, string Subject, string To, DateTime ReceivedAt, string Body);

sealed class MailStore(string directory)
{
    public string? PathFor(string id) => Guid.TryParseExact(id, "N", out _) ? Path.Combine(directory, id + ".eml") : null;
    public void Save(string raw)
    {
        var id = Guid.NewGuid().ToString("N");
        var temp = Path.Combine(directory, id + ".tmp");
        File.WriteAllText(temp, raw, new UTF8Encoding(false));
        File.Move(temp, Path.Combine(directory, id + ".eml"));
    }
    public IReadOnlyList<CapturedMail> List() => Directory.EnumerateFiles(directory, "*.eml")
        .OrderByDescending(File.GetLastWriteTimeUtc).Take(100)
        .Select(path => Read(Path.GetFileNameWithoutExtension(path))).OfType<CapturedMail>().ToList();
    public CapturedMail? Read(string id)
    {
        var path = PathFor(id);
        if (path is null || !File.Exists(path)) return null;
        var raw = File.ReadAllText(path).Replace("\r\n", "\n");
        var split = raw.IndexOf("\n\n", StringComparison.Ordinal);
        var headers = split < 0 ? raw : raw[..split];
        var body = split < 0 ? "" : raw[(split + 2)..];
        headers = Regex.Replace(headers, "\n[ \\t]+", " ");
        string Header(string name) => Regex.Match(headers, "^" + Regex.Escape(name) + @":\s*(.*)$", RegexOptions.Multiline | RegexOptions.IgnoreCase).Groups[1].Value.Trim();
        if (Header("Content-Transfer-Encoding").Equals("base64", StringComparison.OrdinalIgnoreCase))
        {
            try { body = Encoding.UTF8.GetString(Convert.FromBase64String(body)); }
            catch (FormatException) { body = "<pre>" + WebUtility.HtmlEncode(body) + "</pre>"; }
        }
        else if (Header("Content-Transfer-Encoding").Equals("quoted-printable", StringComparison.OrdinalIgnoreCase))
        {
            var unfolded = body.Replace("=\n", "");
            using var bytes = new MemoryStream();
            for (var index = 0; index < unfolded.Length; index++)
            {
                if (unfolded[index] == '=' && index + 2 < unfolded.Length && byte.TryParse(unfolded.Substring(index + 1, 2), System.Globalization.NumberStyles.HexNumber, null, out var value))
                { bytes.WriteByte(value); index += 2; }
                else bytes.Write(Encoding.UTF8.GetBytes(unfolded[index].ToString()));
            }
            body = Encoding.UTF8.GetString(bytes.ToArray());
        }
        if (!Header("Content-Type").StartsWith("text/html", StringComparison.OrdinalIgnoreCase)) body = "<pre>" + WebUtility.HtmlEncode(body) + "</pre>";
        var subject = Regex.Replace(Header("Subject"), @"=\?utf-8\?B\?([^?]+)\?=", match => {
            try { return Encoding.UTF8.GetString(Convert.FromBase64String(match.Groups[1].Value)); }
            catch (FormatException) { return match.Value; }
        }, RegexOptions.IgnoreCase);
        return new(id, subject, Header("To"), File.GetLastWriteTimeUtc(path), body);
    }
}

sealed class DummySmtp(MailStore store, ILogger<DummySmtp> logger) : BackgroundService
{
    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        var listener = new TcpListener(IPAddress.Loopback, 2525);
        listener.Start();
        logger.LogInformation("Dummy SMTP captures locally on 127.0.0.1:2525. Inbox: http://127.0.0.1:8025");
        try {
            while (!stoppingToken.IsCancellationRequested) {
                var client = await listener.AcceptTcpClientAsync(stoppingToken);
                _ = Handle(client, stoppingToken);
            }
        } catch (OperationCanceledException) { }
        finally { listener.Stop(); }
    }
    private async Task Handle(TcpClient client, CancellationToken cancellation)
    {
        using (client) {
            client.ReceiveTimeout = 30000;
            using var timeout = CancellationTokenSource.CreateLinkedTokenSource(cancellation);
            timeout.CancelAfter(TimeSpan.FromMinutes(2));
            var token = timeout.Token;
            using var stream = client.GetStream();
            using var reader = new StreamReader(stream, Encoding.UTF8);
            using var writer = new StreamWriter(stream, new UTF8Encoding(false)) { NewLine = "\r\n", AutoFlush = true };
            try {
                await writer.WriteLineAsync("220 localhost dummy SMTP");
                var recipients = 0;
                var sender = false;
                while (await reader.ReadLineAsync(token) is { } line) {
                    var command = line.Split(' ', 2)[0].ToUpperInvariant();
                    switch (command) {
                        case "EHLO": await writer.WriteLineAsync("250-localhost\r\n250-AUTH LOGIN PLAIN\r\n250 SIZE 10485760"); break;
                        case "HELO": await writer.WriteLineAsync("250 localhost"); break;
                        case "AUTH":
                            if (line.StartsWith("AUTH LOGIN", StringComparison.OrdinalIgnoreCase)) {
                                if (line.Split(' ', StringSplitOptions.RemoveEmptyEntries).Length < 3) {
                                    await writer.WriteLineAsync("334 VXNlcm5hbWU6");
                                    if (await reader.ReadLineAsync(token) is null) return;
                                }
                                await writer.WriteLineAsync("334 UGFzc3dvcmQ6");
                                if (await reader.ReadLineAsync(token) is null) return;
                            } else if (line.Equals("AUTH PLAIN", StringComparison.OrdinalIgnoreCase)) {
                                await writer.WriteLineAsync("334 ");
                                if (await reader.ReadLineAsync(token) is null) return;
                            }
                            await writer.WriteLineAsync("235 Authentication accepted (dummy only)"); break;
                        case "MAIL": sender = true; recipients = 0; await writer.WriteLineAsync("250 OK"); break;
                        case "RCPT": if (sender) recipients++; await writer.WriteLineAsync(sender ? "250 OK" : "503 Send MAIL first"); break;
                        case "DATA":
                            if (!sender || recipients == 0) { await writer.WriteLineAsync("503 Send MAIL and RCPT first"); break; }
                            await writer.WriteLineAsync("354 End with <CRLF>.<CRLF>");
                            var raw = new StringBuilder();
                            var complete = false;
                            while (await reader.ReadLineAsync(token) is { } data) {
                                if (data == ".") { complete = true; break; }
                                if (raw.Length + data.Length > 10 * 1024 * 1024) { await writer.WriteLineAsync("552 Message too large"); return; }
                                raw.Append(data.StartsWith("..", StringComparison.Ordinal) ? data[1..] : data).Append("\r\n");
                            }
                            if (!complete) return;
                            store.Save(raw.ToString());
                            sender = false; recipients = 0;
                            await writer.WriteLineAsync("250 Captured locally; no external delivery"); break;
                        case "RSET": sender = false; recipients = 0; await writer.WriteLineAsync("250 OK"); break;
                        case "NOOP": await writer.WriteLineAsync("250 OK"); break;
                        case "QUIT": await writer.WriteLineAsync("221 Bye"); return;
                        default: await writer.WriteLineAsync("502 Command not supported"); break;
                    }
                }
            } catch (OperationCanceledException) { }
            catch (Exception error) { logger.LogWarning("Dummy SMTP connection closed: {ErrorType}", error.GetType().Name); }
        }
    }
}
