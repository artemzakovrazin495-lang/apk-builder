using System.Diagnostics;
using System.Net.Http.Headers;
using System.Text.Json;
using CmlLib.Core;
using CmlLib.Core.Auth;
using CmlLib.Core.ModLoaders.FabricMC;
using CmlLib.Core.ProcessBuilder;

namespace KriftRonaldu;

public sealed class MainForm : Form
{
    private const string GameVersion = "1.21.4";
    private readonly string gameDir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), ".KriftRonaldu");
    private readonly HttpClient http = new();
    private readonly Label status = new() { AutoSize = true, ForeColor = Color.Gainsboro, Text = "Готов к установке Minecraft 1.21.4" };
    private readonly ProgressBar progress = new() { Dock = DockStyle.Bottom, Height = 12, Style = ProgressBarStyle.Marquee, Visible = false };
    private readonly TextBox nickname = new() { Text = "Player", Width = 210, MaxLength = 16 };
    private readonly NumericUpDown ram = new() { Minimum = 2048, Maximum = 32768, Increment = 512, Value = 4096, Width = 100 };
    private readonly CheckBox sodium = MakeCheck("Sodium — оптимизация FPS", true);
    private readonly CheckBox modMenu = MakeCheck("Mod Menu — меню модов", true);
    private readonly CheckBox betterF3 = MakeCheck("BetterF3 — настраиваемый HUD", true);
    private readonly CheckBox appleSkin = MakeCheck("AppleSkin — индикаторы еды", true);
    private readonly Button installButton = MakeButton("УСТАНОВИТЬ ИГРУ + МОДЫ", Color.FromArgb(224, 45, 57));
    private readonly Button launchButton = MakeButton("ЗАПУСТИТЬ MINECRAFT", Color.FromArgb(45, 145, 95));
    private bool busy;

    public MainForm()
    {
        Text = "KriftRonaldu • top228cheatskrytoi";
        StartPosition = FormStartPosition.CenterScreen;
        ClientSize = new Size(1020, 690);
        MinimumSize = new Size(900, 620);
        BackColor = Color.FromArgb(12, 14, 20);
        ForeColor = Color.White;
        Font = new Font("Segoe UI", 10);
        http.DefaultRequestHeaders.UserAgent.ParseAdd("KriftRonalduLauncher/1.0");
        BuildUi();
    }

    private void BuildUi()
    {
        var header = new Panel { Dock = DockStyle.Top, Height = 78, BackColor = Color.FromArgb(22, 24, 33), Padding = new Padding(24, 12, 24, 8) };
        Controls.Add(header);
        header.Controls.Add(new Label { Text = "KRIFTYANU RONALDU", AutoSize = true, Font = new Font("Segoe UI Black", 22, FontStyle.Bold), ForeColor = Color.White, Location = new Point(20, 8) });
        header.Controls.Add(new Label { Text = "top228cheatskrytoi  •  PVP CLIENT  •  1.21.4", AutoSize = true, Font = new Font("Segoe UI Semibold", 9), ForeColor = Color.FromArgb(242, 90, 100), Location = new Point(25, 48) });

        var body = new TableLayoutPanel { Dock = DockStyle.Fill, Padding = new Padding(18), ColumnCount = 2, RowCount = 1 };
        body.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 54));
        body.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 46));
        Controls.Add(body);

        var left = Card();
        body.Controls.Add(left, 0, 0);
        left.Controls.Add(new Label { Text = "SIUUU!", AutoSize = true, Font = new Font("Segoe UI Black", 48, FontStyle.Italic), ForeColor = Color.FromArgb(235, 48, 61), Location = new Point(28, 25) });
        left.Controls.Add(new Label { Text = "ТВОЙ MINECRAFT.\nТВОИ ПРАВИЛА.", AutoSize = true, Font = new Font("Segoe UI Black", 23, FontStyle.Bold), ForeColor = Color.White, Location = new Point(32, 112) });
        left.Controls.Add(new Label { Text = "Автоматическая установка игры, Java,\nFabric и выбранных PvP/HUD-модов.", AutoSize = true, Font = new Font("Segoe UI", 11), ForeColor = Color.Silver, Location = new Point(34, 190) });

        var settings = new GroupBox { Text = "ПРОФИЛЬ", ForeColor = Color.White, BackColor = Color.FromArgb(26, 28, 38), Location = new Point(28, 275), Size = new Size(420, 120), Font = new Font("Segoe UI Semibold", 10) };
        left.Controls.Add(settings);
        settings.Controls.Add(new Label { Text = "Ник (локальный режим)", AutoSize = true, ForeColor = Color.Silver, Location = new Point(14, 28) });
        nickname.Location = new Point(18, 55);
        settings.Controls.Add(nickname);
        settings.Controls.Add(new Label { Text = "RAM, МБ", AutoSize = true, ForeColor = Color.Silver, Location = new Point(245, 28) });
        ram.Location = new Point(250, 54);
        settings.Controls.Add(ram);

        installButton.Location = new Point(30, 425);
        installButton.Size = new Size(390, 52);
        installButton.Click += async (_, _) => await InstallGame();
        left.Controls.Add(installButton);
        launchButton.Location = new Point(30, 490);
        launchButton.Size = new Size(390, 52);
        launchButton.Click += async (_, _) => await LaunchGame();
        left.Controls.Add(launchButton);
        status.Location = new Point(32, 560);
        status.MaximumSize = new Size(420, 50);
        left.Controls.Add(status);

        var right = Card();
        body.Controls.Add(right, 1, 0);
        right.Controls.Add(new Label { Text = "МОДУЛИ И УЛУЧШЕНИЯ", AutoSize = true, Font = new Font("Segoe UI Black", 17, FontStyle.Bold), ForeColor = Color.White, Location = new Point(22, 22) });
        right.Controls.Add(new Label { Text = "Реальные Fabric-моды, которые будут\nскачаны в папку mods.", AutoSize = true, ForeColor = Color.Silver, Location = new Point(24, 62) });
        var mods = new Panel { Location = new Point(18, 125), Size = new Size(420, 260), BackColor = Color.FromArgb(26, 28, 38), Padding = new Padding(12) };
        right.Controls.Add(mods);
        var checks = new[] { sodium, modMenu, betterF3, appleSkin };
        for (int i = 0; i < checks.Length; i++)
        {
            checks[i].Location = new Point(18, 15 + i * 55);
            mods.Controls.Add(checks[i]);
        }
        right.Controls.Add(new Label {
            Text = "ВНИМАНИЕ\nЛокальный профиль без входа в Microsoft: одиночная игра и серверы, которые разрешают offline-mode. Для официальных серверов нужна лицензия и авторизация. Здесь нет обхода античита, аимбота или скрытых читов.",
            AutoSize = false, Size = new Size(410, 145), ForeColor = Color.FromArgb(255, 190, 130),
            Location = new Point(24, 410), Font = new Font("Segoe UI", 9)
        });
        right.Controls.Add(progress);
    }

    private static Panel Card() => new() { Dock = DockStyle.Fill, BackColor = Color.FromArgb(20, 22, 30), Margin = new Padding(8) };
    private static CheckBox MakeCheck(string text, bool value) => new() { Text = text, Checked = value, AutoSize = false, Width = 380, Height = 40, ForeColor = Color.White, BackColor = Color.FromArgb(26, 28, 38), Font = new Font("Segoe UI Semibold", 10) };
    private static Button MakeButton(string text, Color color) => new() { Text = text, FlatStyle = FlatStyle.Flat, BackColor = color, ForeColor = Color.White, Font = new Font("Segoe UI", 10, FontStyle.Bold), Cursor = Cursors.Hand };

    private async Task InstallGame()
    {
        if (busy || !ValidNickname()) return;
        SetBusy(true);
        try
        {
            Directory.CreateDirectory(gameDir);
            var path = new MinecraftPath(gameDir);
            var launcher = new MinecraftLauncher(path);
            launcher.FileProgressChanged += (_, e) => SetStatusSafe("Загрузка: " + e.Name);
            launcher.ByteProgressChanged += (_, e) => SetStatusSafe($"Загрузка файлов: {FormatBytes(e.ProgressedBytes)} / {FormatBytes(e.TotalBytes)}");

            SetStatus("Подготовка Minecraft " + GameVersion + "...");
            var fabric = new FabricInstaller(http);
            string fabricVersion = await fabric.Install(GameVersion, path);
            SetStatus("Скачивание Minecraft, библиотек и Java Runtime...");
            await launcher.InstallAsync(fabricVersion);

            var selected = new List<string>();
            if (sodium.Checked) selected.Add("sodium");
            if (modMenu.Checked) selected.Add("modmenu");
            if (betterF3.Checked) selected.Add("betterf3");
            if (appleSkin.Checked) selected.Add("appleskin");
            if (selected.Count > 0)
            {
                SetStatus("Загрузка Fabric API...");
                await InstallMod("fabric-api");
                foreach (var slug in selected)
                {
                    SetStatus("Установка мода: " + slug);
                    await InstallMod(slug);
                }
            }

            SetStatus("Готово! Minecraft " + GameVersion + " + Fabric установлен.");
            MessageBox.Show(this, "Установка завершена. Нажми «Запустить Minecraft».", "KriftRonaldu", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
        catch (Exception ex)
        {
            SetStatus("Ошибка установки: " + ex.Message);
            MessageBox.Show(this, ex.ToString(), "Ошибка установки", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
        finally { SetBusy(false); }
    }

    private async Task InstallMod(string slug)
    {
        var gameVersions = Uri.EscapeDataString("[\"1.21.4\"]");
        var loaders = Uri.EscapeDataString("[\"fabric\"]");
        var url = $"https://api.modrinth.com/v2/project/{slug}/version?game_versions={gameVersions}&loaders={loaders}";
        using var response = await http.GetAsync(url);
        response.EnsureSuccessStatusCode();
        await using var stream = await response.Content.ReadAsStreamAsync();
        var versions = await JsonSerializer.DeserializeAsync<List<ModrinthVersion>>(stream, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
        var version = versions?.FirstOrDefault(v => v.VersionType == "release") ?? versions?.FirstOrDefault();
        var file = version?.Files?.FirstOrDefault(f => f.Primary) ?? version?.Files?.FirstOrDefault();
        if (file is null || string.IsNullOrWhiteSpace(file.Url))
            throw new InvalidOperationException("Для мода " + slug + " не найдена сборка под Fabric 1.21.4.");
        var modsDir = Path.Combine(gameDir, "mods");
        Directory.CreateDirectory(modsDir);
        var target = Path.Combine(modsDir, Path.GetFileName(file.Filename ?? slug + ".jar"));
        var bytes = await http.GetByteArrayAsync(file.Url);
        await File.WriteAllBytesAsync(target, bytes);
    }

    private async Task LaunchGame()
    {
        if (busy || !ValidNickname()) return;
        SetBusy(true);
        try
        {
            var path = new MinecraftPath(gameDir);
            var launcher = new MinecraftLauncher(path);
            SetStatus("Проверка файлов и подготовка запуска...");
            var fabric = new FabricInstaller(http);
            var loader = await fabric.GetFirstLoader(GameVersion) ?? throw new InvalidOperationException("Fabric пока недоступен.");
            string fabricVersion = FabricInstaller.GetVersionName(GameVersion, loader.Version ?? throw new InvalidOperationException("Версия Fabric не определена."));
            await launcher.InstallAsync(fabricVersion);
            var options = new MLaunchOption
            {
                Session = MSession.CreateOfflineSession(nickname.Text.Trim()),
                MaximumRamMb = (int)ram.Value
            };
            var process = await launcher.BuildProcessAsync(fabricVersion, options);
            process.Start();
            SetStatus("Minecraft запущен. Приятной игры!");
        }
        catch (Exception ex)
        {
            SetStatus("Не удалось запустить: " + ex.Message);
            MessageBox.Show(this, ex.ToString(), "Ошибка запуска", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
        finally { SetBusy(false); }
    }

    private bool ValidNickname()
    {
        var value = nickname.Text.Trim();
        if (value.Length is < 3 or > 16 || value.Any(c => !char.IsAsciiLetterOrDigit(c) && c != '_'))
        {
            MessageBox.Show(this, "Ник должен содержать 3–16 символов: латинские буквы, цифры или _.", "Проверь ник", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            return false;
        }
        return true;
    }

    private void SetBusy(bool value)
    {
        busy = value;
        installButton.Enabled = !value;
        launchButton.Enabled = !value;
        progress.Visible = value;
        progress.Style = value ? ProgressBarStyle.Marquee : ProgressBarStyle.Blocks;
    }
    private void SetStatus(string value) => status.Text = value;
    private void SetStatusSafe(string value)
    {
        if (IsDisposed) return;
        if (InvokeRequired) BeginInvoke(new Action(() => status.Text = value));
        else status.Text = value;
    }
    private static string FormatBytes(long bytes) => bytes <= 0 ? "—" : (bytes / 1024d / 1024d).ToString("0.0") + " МБ";

    private sealed class ModrinthVersion
    {
        public string? VersionType { get; set; }
        public List<ModrinthFile>? Files { get; set; }
    }
    private sealed class ModrinthFile
    {
        public bool Primary { get; set; }
        public string? Url { get; set; }
        public string? Filename { get; set; }
    }
}