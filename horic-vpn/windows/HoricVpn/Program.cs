using System.Diagnostics;
using System.Security.Principal;

namespace HoricVPN;

internal static class Program
{
    [STAThread]
    static void Main()
    {
        ApplicationConfiguration.Initialize();
        Application.Run(new MainForm());
    }
}

internal sealed class MainForm : Form
{
    private readonly Label status = new();
    private readonly Label configLabel = new();
    private string? configPath;
    private const string TunnelName = "HoricVPN";

    public MainForm()
    {
        Text = "Horic VPN";
        Width = 520;
        Height = 620;
        MinimumSize = new Size(480, 560);
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Color.FromArgb(8, 13, 24);
        ForeColor = Color.White;
        Font = new Font("Segoe UI", 10);
        BuildUi();
        RefreshState();
    }

    private void BuildUi()
    {
        var title = new Label { Text = "HORIC", Font = new Font("Segoe UI", 14, FontStyle.Bold), ForeColor = Color.White, AutoSize = true, Location = new Point(32, 24) };
        var vpn = new Label { Text = "VPN", Font = new Font("Segoe UI", 34, FontStyle.Bold), ForeColor = Color.FromArgb(124, 92, 255), AutoSize = true, Location = new Point(30, 48) };
        var subtitle = new Label { Text = "WIREGUARD • PRIVATE CONNECTION", ForeColor = Color.FromArgb(155, 168, 194), AutoSize = true, Location = new Point(34, 112) };
        status.SetBounds(30, 165, 440, 42);
        status.Font = new Font("Segoe UI", 18, FontStyle.Bold);
        status.TextAlign = ContentAlignment.MiddleCenter;
        configLabel.SetBounds(34, 250, 430, 50);
        configLabel.ForeColor = Color.FromArgb(190, 201, 220);
        configLabel.Text = "Конфигурация не добавлена";
        var import = MakeButton("ИМПОРТИРОВАТЬ .CONF", 34, 330, Color.FromArgb(36, 49, 75));
        import.Click += (_, _) => ImportConfig();
        var connect = MakeButton("ПОДКЛЮЧИТЬ", 34, 395, Color.FromArgb(124, 92, 255));
        connect.Click += (_, _) => Connect();
        var disconnect = MakeButton("ОТКЛЮЧИТЬ", 34, 460, Color.FromArgb(182, 61, 88));
        disconnect.Click += (_, _) => Disconnect();
        var note = new Label {
            Text = "Нужны установленный WireGuard for Windows и личный WireGuard .conf.\nКлючи остаются на этом компьютере.",
            ForeColor = Color.FromArgb(155, 168, 194), AutoSize = false, TextAlign = ContentAlignment.MiddleCenter
        };
        note.SetBounds(24, 530, 450, 45);
        Controls.AddRange([title, vpn, subtitle, status, configLabel, import, connect, disconnect, note]);
    }

    private Button MakeButton(string text, int x, int y, Color color)
    {
        return new Button {
            Text = text, Location = new Point(x, y), Size = new Size(430, 48),
            FlatStyle = FlatStyle.Flat, BackColor = color, ForeColor = Color.White,
            Font = new Font("Segoe UI", 10, FontStyle.Bold), Cursor = Cursors.Hand
        };
    }

    private void ImportConfig()
    {
        using var dialog = new OpenFileDialog { Filter = "WireGuard config (*.conf)|*.conf|All files (*.*)|*.*", Title = "Выбери WireGuard-конфигурацию" };
        if (dialog.ShowDialog(this) != DialogResult.OK) return;
        var text = File.ReadAllText(dialog.FileName);
        if (!text.Contains("[Interface]") || !text.Contains("[Peer]"))
        {
            MessageBox.Show(this, "Файл не похож на WireGuard .conf.", "Horic VPN", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            return;
        }
        var folder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "HoricVPN");
        Directory.CreateDirectory(folder);
        configPath = Path.Combine(folder, TunnelName + ".conf");
        File.Copy(dialog.FileName, configPath, true);
        configLabel.Text = Path.GetFileName(dialog.FileName) + " • сохранено локально";
        status.Text = "КОНФИГУРАЦИЯ ГОТОВА";
    }

    private string? FindWireGuard()
    {
        var candidates = new[] {
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "WireGuard", "wireguard.exe"),
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86), "WireGuard", "wireguard.exe")
        };
        return candidates.FirstOrDefault(File.Exists);
    }

    private void Connect()
    {
        if (string.IsNullOrWhiteSpace(configPath) || !File.Exists(configPath))
        {
            MessageBox.Show(this, "Сначала импортируй файл .conf.", "Horic VPN");
            return;
        }
        var exe = FindWireGuard();
        if (exe is null)
        {
            MessageBox.Show(this, "Не найден WireGuard for Windows. Установи официальный клиент WireGuard, затем запусти Horic VPN снова.", "Требуется WireGuard", MessageBoxButtons.OK, MessageBoxIcon.Information);
            return;
        }
        RunElevated(exe, $"/installtunnelservice \"{configPath}\"");
        status.Text = "ЗАПРОС НА ПОДКЛЮЧЕНИЕ ОТПРАВЛЕН";
    }

    private void Disconnect()
    {
        var exe = FindWireGuard();
        if (exe is null) { status.Text = "WireGuard не установлен"; return; }
        RunElevated(exe, $"/uninstalltunnelservice {TunnelName}");
        status.Text = "ЗАПРОС НА ОТКЛЮЧЕНИЕ ОТПРАВЛЕН";
    }

    private void RunElevated(string exe, string args)
    {
        try
        {
            Process.Start(new ProcessStartInfo(exe, args) { UseShellExecute = true, Verb = "runas" });
        }
        catch (System.ComponentModel.Win32Exception ex) when (ex.NativeErrorCode == 1223)
        {
            status.Text = "Запрос прав администратора отменён";
            return;
        }
        catch (Exception ex)
        {
            MessageBox.Show(this, ex.Message, "Horic VPN", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    private void RefreshState()
    {
        status.Text = "НЕ ПОДКЛЮЧЕНО";
    }
}
