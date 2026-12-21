using System.Text.Json;
using CmlLib.Core;
using CmlLib.Core.Auth;
using CmlLib.Core.ModLoaders.FabricMC;
using CmlLib.Core.ProcessBuilder;

namespace KriftRonaldu;

public sealed class MainForm : Form
{
    private const string PvpVersion = "1.21.4";
    private const string RonaldoImageUrl = "https://toppng.com/uploads/preview/ronaldo-render-cristiano-ronaldo-portugal-11563507748gk0zbuigpt.png";
    private readonly string gameDir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), ".KriftRonaldu");
    private readonly HttpClient http = new();
    private readonly Label status = new() { AutoSize = true, ForeColor = Color.Gainsboro, Text = "Подключение к каталогу Minecraft..." };
    private readonly ProgressBar progress = new() { Dock = DockStyle.Bottom, Height = 12, Style = ProgressBarStyle.Marquee, Visible = false };
    private readonly TextBox nickname = new() { Text = "Player", Width = 180, MaxLength = 16 };
    private readonly ComboBox versionPicker = new() { Width = 245, DropDownStyle = ComboBoxStyle.DropDownList };
    private readonly NumericUpDown ram = new() { Minimum = 2048, Maximum = 32768, Increment = 512, Value = 4096, Width = 100 };
    private readonly PictureBox ronaldo = new() { Size = new Size(175, 205), SizeMode = PictureBoxSizeMode.Zoom, BackColor = Color.FromArgb(26, 28, 38) };
    private readonly CheckBox pvpClient = MakeCheck("Fabric PvP/HUD client (1.21.4)", true);
    private readonly CheckBox hudEditor = MakeCheck("HUD Layout Editor — меню Right Shift", true);
    private readonly CheckBox sodium = MakeCheck("Sodium — оптимизация FPS", true);
    private readonly CheckBox modMenu = MakeCheck("Mod Menu — список модов", true);
    private readonly CheckBox appleSkin = MakeCheck("AppleSkin — индикаторы еды", false);
    private readonly Button installButton = MakeButton("УСТАНОВИТЬ ВЫБРАННУЮ ВЕРСИЮ", Color.FromArgb(224, 45, 57));
    private readonly Button launchButton = MakeButton("ЗАПУСТИТЬ MINECRAFT", Color.FromArgb(45, 145, 95));
    private readonly Button refreshButton = MakeButton("↻", Color.FromArgb(55, 60, 75));
    private bool busy;

    public MainForm()
    {
        Text = "KriftRonaldu • top228cheatskrytoi";
        StartPosition = FormStartPosition.CenterScreen;
        ClientSize = new Size(1050, 720);
        MinimumSize = new Size(950, 660);
        BackColor = Color.FromArgb(12, 14, 20);
        ForeColor = Color.White;
        Font = new Font("Segoe UI", 10);
        http.DefaultRequestHeaders.UserAgent.ParseAdd("KriftRonalduLauncher/1.1 (Minecraft launcher)");
        BuildUi();
        Shown += async (_, _) =>
        {
            await LoadRonaldoImage();
            await LoadVersions();
        };
    }

    private void BuildUi()
    {
        var header = new Panel { Dock = DockStyle.Top, Height = 82, BackColor = Color.FromArgb(22, 24, 33), Padding = new Padding(24, 12, 24, 8) };
        Controls.Add(header);
        header.Controls.Add(new Label { Text = "KRIFTYANU RONALDU", AutoSize = true, Font = new Font("Segoe UI Black", 23, FontStyle.Bold), ForeColor = Color.White, Location = new Point(20, 7) });
        header.Controls.Add(new Label { Text = "top228cheatskrytoi  •  PVP CLIENT  •  AUTO INSTALLER", AutoSize = true, Font = new Font("Segoe UI Semibold", 9), ForeColor = Color.FromArgb(242, 90, 100), Location = new Point(25, 50) });

        var body = new TableLayoutPanel { Dock = DockStyle.Fill, Padding = new Padding(16), ColumnCount = 2, RowCount = 1 };
        body.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 54));
        body.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 46));
        Controls.Add(body);

        var left = Card();
        body.Controls.Add(left, 0, 0);
        left.Controls.Add(new Label { Text = "SIUUU!", AutoSize = true, Font = new Font("Segoe UI Black", 45, FontStyle.Italic), ForeColor = Color.FromArgb(235, 48, 61), Location = new Point(25, 20) });
        left.Controls.Add(new Label { Text = "ТВОЙ MINECRAFT.\nТВОЙ PVP-КЛИЕНТ.", AutoSize = true, Font = new Font("Segoe UI Black", 20, FontStyle.Bold), ForeColor = Color.White, Location = new Point(30, 102) });
        left.Controls.Add(new Label { Text = "Сам скачивает версии, игровые файлы,\nJava Runtime, Fabric и моды.", AutoSize = true, Font = new Font("Segoe UI", 10), ForeColor = Color.Silver, Location = new Point(32, 172) });
        ronaldo.Location = new Point(280, 24);
        ronaldo.Size = new Size(175, 205);
        left.Controls.Add(ronaldo);

        var settings = new GroupBox { Text = "ПРОФИЛЬ И ВЕРСИЯ", ForeColor = Color.White, BackColor = Color.FromArgb(26, 28, 38), Location = new Point(24, 250), Size = new Size(440, 165), Font = new Font("Segoe UI Semibold", 10) };
        left.Controls.Add(settings);
        settings.Controls.Add(new Label { Text = "Ник (локальный профиль)", AutoSize = true, ForeColor = Color.Silver, Location = new Point(14, 26) });
        nickname.Location = new Point(18, 51);
        settings.Controls.Add(nickname);
        settings.Controls.Add(new Label { Text = "RAM, МБ", AutoSize = true, ForeColor = Color.Silver, Location = new Point(250, 26) });
        ram.Location = new Point(255, 50);
        settings.Controls.Add(ram);
        settings.Controls.Add(new Label { Text = "Версия Minecraft (каталог Mojang)", AutoSize = true, ForeColor = Color.Silver, Location = new Point(14, 88) });
        versionPicker.Location = new Point(18, 113);
        versionPicker.Width = 325;
        settings.Controls.Add(versionPicker);
        refreshButton.Location = new Point(355, 111);
        refreshButton.Size = new Size(58, 31);
        refreshButton.Click += async (_, _) => await LoadVersions();
        settings.Controls.Add(refreshButton);

        installButton.Location = new Point(28, 440);
        installButton.Size = new Size(410, 52);
        installButton.Click += async (_, _) => await InstallGame();
        left.Controls.Add(installButton);
        launchButton.Location = new Point(28, 505);
        launchButton.Size = new Size(410, 52);
        launchButton.Click += async (_, _) => await LaunchGame();
        left.Controls.Add(launchButton);
        status.Location = new Point(30, 572);
        status.MaximumSize = new Size(430, 58);
        left.Controls.Add(status);

        var right = Card();
        body.Controls.Add(right, 1, 0);
        right.Controls.Add(new Label { Text = "МОДУЛИ И УЛУЧШЕНИЯ", AutoSize = true, Font = new Font("Segoe UI Black", 17, FontStyle.Bold), ForeColor = Color.White, Location = new Point(22, 22) });
        right.Controls.Add(new Label { Text = "Для Minecraft 1.21.4 установится Fabric-клиент.", AutoSize = true, ForeColor = Color.Silver, Location = new Point(24, 62) });
        var mods = new Panel { Location = new Point(18, 112), Size = new Size(445, 330), BackColor = Color.FromArgb(26, 28, 38), Padding = new Padding(12) };
        right.Controls.Add(mods);
        var checks = new[] { pvpClient, hudEditor, sodium, modMenu, appleSkin };
        for (int i = 0; i < checks.Length; i++)
        {
            checks[i].Location = new Point(18, 14 + i * 55);
            mods.Controls.Add(checks[i]);
        }
        versionPicker.SelectedIndexChanged += (_, _) => UpdatePvpAvailability();
        right.Controls.Add(new Label {
            Text = "RIGHT SHIFT В ИГРЕ\nHUD Layout Editor открывает меню настройки. В нём доступны HUD, CPS/FPS, координаты, броня, клавиши, зум и Toggle Sprint. Это клиентские визуальные/QoL-модули; автоматизация боёв и обход античита не добавляются.\n\nДля официальных серверов нужна лицензия Minecraft и авторизация Microsoft. Локальный профиль подходит для одиночной игры и серверов, разрешающих offline-mode.",
            AutoSize = false, Size = new Size(425, 190), ForeColor = Color.FromArgb(255, 190, 130),
            Location = new Point(24, 465), Font = new Font("Segoe UI", 9)
        });
        right.Controls.Add(progress);
    }

    private static Panel Card() => new() { Dock = DockStyle.Fill, BackColor = Color.FromArgb(20, 22, 30), Margin = new Padding(8) };
    private static CheckBox MakeCheck(string text, bool value) => new() { Text = text, Checked = value, AutoSize = false, Width = 410, Height = 40, ForeColor = Color.White, BackColor = Color.FromArgb(26, 28, 38), Font = new Font("Segoe UI Semibold", 10) };
    private static Button MakeButton(string text, Color color) => new() { Text = text, FlatStyle = FlatStyle.Flat, BackColor = color, ForeColor = Color.White, Font = new Font("Segoe UI", 10, FontStyle.Bold), Cursor = Cursors.Hand };

    private async Task LoadVersions()
    {
        if (busy) return;
        SetBusy(true);
        try
        {
            SetStatus("Получаю список версий с серверов Minecraft...");
            var launcher = new MinecraftLauncher(new MinecraftPath(gameDir));
            var versions = await launcher.GetAllVersionsAsync();
            var names = versions.Select(v => v.Name).Where(n => !string.IsNullOrWhiteSpace(n)).Distinct().ToList();
            versionPicker.BeginUpdate();
            versionPicker.Items.Clear();
            foreach (var name in names) versionPicker.Items.Add(name);
            var preferred = versionPicker.Items.IndexOf(PvpVersion);
            versionPicker.SelectedIndex = preferred >= 0 ? preferred : (versionPicker.Items.Count > 0 ? 0 : -1);
            versionPicker.EndUpdate();
            UpdatePvpAvailability();
            SetStatus($"Найдено версий: {names.Count}. Выбери нужную версию.");
        }
        catch (Exception ex)
        {
            SetStatus("Не удалось получить каталог версий: " + ex.Message);
            if (versionPicker.Items.Count == 0) versionPicker.Items.Add(PvpVersion);
            if (versionPicker.SelectedIndex < 0) versionPicker.SelectedIndex = 0;
        }
        finally { SetBusy(false); }
    }

    private void UpdatePvpAvailability()
    {
        bool supported = string.Equals(versionPicker.SelectedItem?.ToString(), PvpVersion, StringComparison.Ordinal);
        pvpClient.Enabled = supported;
        hudEditor.Enabled = supported && pvpClient.Checked;
        sodium.Enabled = supported && pvpClient.Checked;
        modMenu.Enabled = supported && pvpClient.Checked;
        appleSkin.Enabled = supported && pvpClient.Checked;
    }

    private async Task LoadRonaldoImage()
    {
        try
        {
            var bytes = await http.GetByteArrayAsync(RonaldoImageUrl);
            using var ms = new MemoryStream(bytes);
            using var image = Image.FromStream(ms);
            ronaldo.Image = new Bitmap(image);
        }
        catch
        {
            ronaldo.Image = null;
            ronaldo.BackColor = Color.FromArgb(36, 38, 48);
        }
    }

    private async Task InstallGame()
    {
        if (busy || !ValidNickname()) return;
        string? selectedVersion = versionPicker.SelectedItem?.ToString();
        if (string.IsNullOrWhiteSpace(selectedVersion))
        {
            MessageBox.Show(this, "Сначала загрузи каталог и выбери версию Minecraft.", "Версия не выбрана", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            return;
        }

        SetBusy(true);
        try
        {
            Directory.CreateDirectory(gameDir);
            var path = new MinecraftPath(gameDir);
            var launcher = new MinecraftLauncher(path);
            launcher.FileProgressChanged += (_, e) => SetStatusSafe("Загрузка: " + e.Name);
            launcher.ByteProgressChanged += (_, e) => SetStatusSafe($"Загрузка файлов: {FormatBytes(e.ProgressedBytes)} / {FormatBytes(e.TotalBytes)}");

            string installVersion = selectedVersion;
            if (selectedVersion == PvpVersion && pvpClient.Checked)
            {
                SetStatus("Установка Fabric для Minecraft " + selectedVersion + "...");
                var fabric = new FabricInstaller(http);
                installVersion = await fabric.Install(selectedVersion, path);
            }

            SetStatus("Скачивание Minecraft " + selectedVersion + ", библиотек, ресурсов и Java Runtime...");
            await launcher.InstallAsync(installVersion);

            if (selectedVersion == PvpVersion && pvpClient.Checked)
            {
                SetStatus("Установка зависимостей Fabric API и выбранных модов...");
                await InstallMod("fabric-api");
                if (hudEditor.Checked) await InstallMod("hud-layout-editor");
                if (sodium.Checked) await InstallMod("sodium");
                if (modMenu.Checked) await InstallMod("modmenu");
                if (appleSkin.Checked) await InstallMod("appleskin");
            }

            SetStatus("Готово! Minecraft " + selectedVersion + " установлен.");
            MessageBox.Show(this, "Установка завершена. Можно запускать игру.", "KriftRonaldu", MessageBoxButtons.OK, MessageBoxIcon.Information);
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
            throw new InvalidOperationException("Для мода " + slug + " не найдена совместимая сборка Minecraft 1.21.4.");
        var modsDir = Path.Combine(gameDir, "mods");
        Directory.CreateDirectory(modsDir);
        var target = Path.Combine(modsDir, Path.GetFileName(file.Filename ?? slug + ".jar"));
        var bytes = await http.GetByteArrayAsync(file.Url);
        await File.WriteAllBytesAsync(target, bytes);
    }

    private async Task LaunchGame()
    {
        if (busy || !ValidNickname()) return;
        string? selectedVersion = versionPicker.SelectedItem?.ToString();
        if (string.IsNullOrWhiteSpace(selectedVersion)) return;

        SetBusy(true);
        try
        {
            var path = new MinecraftPath(gameDir);
            var launcher = new MinecraftLauncher(path);
            launcher.ByteProgressChanged += (_, e) => SetStatusSafe($"Проверка файлов: {FormatBytes(e.ProgressedBytes)} / {FormatBytes(e.TotalBytes)}");
            string launchVersion = selectedVersion;
            if (selectedVersion == PvpVersion && pvpClient.Checked)
            {
                var fabric = new FabricInstaller(http);
                var loader = await fabric.GetFirstLoader(PvpVersion) ?? throw new InvalidOperationException("Fabric пока недоступен.");
                launchVersion = FabricInstaller.GetVersionName(PvpVersion, loader.Version ?? throw new InvalidOperationException("Версия Fabric не определена."));
            }

            SetStatus("Проверка файлов и подготовка запуска...");
            await launcher.InstallAsync(launchVersion);
            var options = new MLaunchOption
            {
                Session = MSession.CreateOfflineSession(nickname.Text.Trim()),
                MaximumRamMb = (int)ram.Value
            };
            var process = await launcher.BuildProcessAsync(launchVersion, options);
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
        refreshButton.Enabled = !value;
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