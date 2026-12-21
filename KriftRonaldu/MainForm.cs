using System.Diagnostics;
using System.Drawing.Drawing2D;

namespace KriftRonaldu;

public sealed class MainForm : Form
{
    readonly Color bg = Color.FromArgb(13, 14, 19);
    readonly Color panel = Color.FromArgb(24, 25, 33);
    readonly Color red = Color.FromArgb(235, 45, 55);
    readonly FlowLayoutPanel modules = new() { Dock = DockStyle.Fill, FlowDirection = FlowDirection.TopDown, WrapContents = false, AutoScroll = true, Padding = new Padding(12) };
    readonly Label status = new() { AutoSize = true, ForeColor = Color.Silver, Text = "Minecraft 1.21.4 • Ready" };

    public MainForm()
    {
        Text = "KriftRonaldu • top228cheatskrytoi";
        ClientSize = new Size(1000, 650);
        MinimumSize = new Size(850, 560);
        BackColor = bg;
        ForeColor = Color.White;
        Font = new Font("Segoe UI", 10);
        BuildUi();
    }

    void BuildUi()
    {
        var root = new TableLayoutPanel { Dock = DockStyle.Fill, ColumnCount = 2, RowCount = 1, Padding = new Padding(18) };
        root.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 58));
        root.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 42));
        Controls.Add(root);

        var hero = new Panel { Dock = DockStyle.Fill, BackColor = panel, Padding = new Padding(28) };
        hero.Paint += (_, e) =>
        {
            e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
            using var brush = new LinearGradientBrush(hero.ClientRectangle, Color.FromArgb(60, 25, 28), Color.FromArgb(20, 20, 28), 35f);
            e.Graphics.FillRectangle(brush, hero.ClientRectangle);
        };
        root.Controls.Add(hero, 0, 0);

        var brand = new Label { Text = "KRIFTYANU\nRONALDU", Font = new Font("Segoe UI Black", 34, FontStyle.Bold), ForeColor = Color.White, AutoSize = true, Location = new Point(28, 35) };
        hero.Controls.Add(brand);
        var ronaldo = new Label { Text = "SIUUU!", Font = new Font("Segoe UI Black", 54, FontStyle.Bold | FontStyle.Italic), ForeColor = red, AutoSize = true, Location = new Point(30, 180) };
        hero.Controls.Add(ronaldo);
        hero.Controls.Add(new Label { Text = "top228cheatskrytoi  •  PVP EDITION", ForeColor = Color.Gainsboro, AutoSize = true, Location = new Point(34, 275) });
        hero.Controls.Add(new Label { Text = "MINECRAFT JAVA 1.21.4", ForeColor = Color.FromArgb(255, 125, 125), Font = new Font("Segoe UI Semibold", 12), AutoSize = true, Location = new Point(34, 315) });

        var launch = new Button { Text = "ЗАПУСТИТЬ MINECRAFT", Location = new Point(32, 390), Size = new Size(290, 54), FlatStyle = FlatStyle.Flat, BackColor = red, ForeColor = Color.White, Font = new Font("Segoe UI", 11, FontStyle.Bold), Cursor = Cursors.Hand };
        launch.FlatAppearance.BorderSize = 0;
        launch.Click += (_, _) => LaunchMinecraft();
        hero.Controls.Add(launch);
        status.Location = new Point(34, 465);
        hero.Controls.Add(status);

        var right = new Panel { Dock = DockStyle.Fill, BackColor = panel, Padding = new Padding(18) };
        root.Controls.Add(right, 1, 0);
        right.Controls.Add(new Label { Text = "PVP MODULES", Font = new Font("Segoe UI", 17, FontStyle.Bold), ForeColor = Color.White, AutoSize = true, Location = new Point(18, 18) });
        modules.Location = new Point(10, 65);
        modules.Size = new Size(390, 450);
        modules.Anchor = AnchorStyles.Top | AnchorStyles.Bottom | AnchorStyles.Left | AnchorStyles.Right;
        right.Controls.Add(modules);
        AddToggle("CPS Counter", true);
        AddToggle("FPS Counter", true);
        AddToggle("Keystrokes HUD", true);
        AddToggle("Toggle Sprint indicator", false);
        AddToggle("Zoom indicator", false);
        AddToggle("Armor HUD indicator", true);
        right.Controls.Add(new Label { Text = "Demo UI: переключатели пока не подключены к игре.", ForeColor = Color.Gray, AutoSize = false, Size = new Size(370, 42), Anchor = AnchorStyles.Bottom | AnchorStyles.Left, Location = new Point(18, 530) });
    }

    void AddToggle(string name, bool enabled)
    {
        var cb = new CheckBox { Text = name, Checked = enabled, AutoSize = false, Width = 330, Height = 48, ForeColor = Color.White, Font = new Font("Segoe UI Semibold", 11), BackColor = panel, Padding = new Padding(8) };
        cb.CheckedChanged += (_, _) => status.Text = $"{name}: {(cb.Checked ? "ON" : "OFF")} • demo";
        modules.Controls.Add(cb);
    }

    void LaunchMinecraft()
    {
        string[] candidates = {
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86), "Minecraft Launcher", "MinecraftLauncher.exe"),
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "Minecraft Launcher", "MinecraftLauncher.exe")
        };
        var exe = candidates.FirstOrDefault(File.Exists);
        if (exe is null)
        {
            status.Text = "Minecraft Launcher не найден. Установи официальный лаунчер.";
            return;
        }
        try { Process.Start(new ProcessStartInfo(exe) { UseShellExecute = true }); status.Text = "Официальный лаунчер запущен."; }
        catch (Exception ex) { status.Text = "Ошибка запуска: " + ex.Message; }
    }
}
