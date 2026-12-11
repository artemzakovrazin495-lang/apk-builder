// Виртуальное "ядро" песочницы: VFS в памяти, модель uid/прав, процессы, снапшоты.
// Ни одной операции над реальной ФС/процессами Android: всё только над структурами ниже.
#include <jni.h>
#include <string>
#include <map>
#include <memory>
#include <vector>
#include <sstream>
#include <mutex>
#include <algorithm>
#include <cstdlib>
#include <cstdio>
#include <cctype>
#include <cstdint>

namespace {
struct Node {
    bool dir = false; std::string data; int uid = 0; int mode = 0644;
    std::map<std::string, std::shared_ptr<Node>> kids;
};
using NP = std::shared_ptr<Node>;
struct Proc { int pid; std::string name; int uid; };

struct Kernel {
    NP root; std::string cwd = "/var/mobile";
    int uid = 501; int version = 16; bool jb = false;
    std::vector<Proc> procs;
    std::mutex m;
} K;

NP mk(bool dir, int uid, int mode, const std::string& d = "") {
    auto n = std::make_shared<Node>(); n->dir = dir; n->uid = uid; n->mode = mode; n->data = d; return n;
}

std::vector<std::string> split(const std::string& s, char c) {
    std::vector<std::string> out; std::string cur;
    for (char ch : s) { if (ch == c) { if (!cur.empty()) out.push_back(cur); cur.clear(); } else cur += ch; }
    if (!cur.empty()) out.push_back(cur);
    return out;
}
std::vector<std::string> splitKeep(const std::string& s, char c) {
    std::vector<std::string> out; std::string cur;
    for (char ch : s) { if (ch == c) { out.push_back(cur); cur.clear(); } else cur += ch; }
    out.push_back(cur);
    return out;
}

std::string normalize(const std::string& p) {
    std::string full = (!p.empty() && p[0] == '/') ? p : K.cwd + "/" + p;
    std::vector<std::string> parts;
    for (auto& s : split(full, '/')) {
        if (s == ".") continue;
        if (s == "..") { if (!parts.empty()) parts.pop_back(); continue; }
        parts.push_back(s);
    }
    std::string r; for (auto& s : parts) r += "/" + s;
    return r.empty() ? "/" : r;
}

NP lookup(const std::string& abs) {
    NP cur = K.root;
    for (auto& s : split(abs, '/')) {
        if (!cur->dir) return nullptr;
        auto it = cur->kids.find(s);
        if (it == cur->kids.end()) return nullptr;
        cur = it->second;
    }
    return cur;
}

bool parentOf(const std::string& abs, NP& parent, std::string& name, std::string& parentAbs) {
    auto parts = split(abs, '/');
    if (parts.empty()) return false;
    name = parts.back(); parts.pop_back();
    if (name.find('|') != std::string::npos) return false;   // разделитель формата снапшота
    parentAbs.clear(); for (auto& s : parts) parentAbs += "/" + s;
    if (parentAbs.empty()) parentAbs = "/";
    parent = lookup(parentAbs);
    return parent && parent->dir;
}

bool starts(const std::string& s, const char* p) { return s.rfind(p, 0) == 0; }

// /System пишется только root и только после jailbreak (rootfs rw в модели).
bool rootAllowed(const std::string& abs) { return !(starts(abs, "/System") && !K.jb); }
bool canWrite(const NP& n, const std::string& abs) {
    if (K.uid == 0) return rootAllowed(abs);
    return n->uid == K.uid && (n->mode & 0200);
}

void mkdirs(const std::string& abs, int uid, int mode) {
    NP cur = K.root;
    for (auto& s : split(abs, '/')) {
        auto it = cur->kids.find(s);
        if (it == cur->kids.end()) it = cur->kids.emplace(s, mk(true, uid, mode)).first;
        cur = it->second;
    }
}

void putFile(const std::string& abs, int uid, int mode, const std::string& data) {
    NP p; std::string name, pabs;
    mkdirs(abs.substr(0, abs.find_last_of('/')), uid, 0755);
    if (parentOf(abs, p, name, pabs)) p->kids[name] = mk(false, uid, mode, data);
}

void resetProcs() {
    K.procs = { {1, "launchd", 0}, {52, "backboardd", 0}, {120, "SpringBoard", 501}, {121, "MobileSafari", 501} };
    if (K.jb) K.procs.push_back({300, "jbd", 0});
}

void boot(int version) {
    K.root = mk(true, 0, 0755);
    K.version = version; K.uid = 501; K.jb = false; K.cwd = "/var/mobile";
    const char* ver = version == 26 ? "26.0 (sandbox profile)" : "16.x (sandbox profile)";
    mkdirs("/System/Library/CoreServices", 0, 0755);
    putFile("/System/Library/CoreServices/SystemVersion.plist", 0, 0644,
            std::string("ProductName: iOS\nProductVersion: ") + ver + "\n");
    mkdirs("/Applications/Safari.app", 0, 0755);
    mkdirs("/Applications/Settings.app", 0, 0755);
    mkdirs("/var/mobile/Documents", 501, 0755);
    mkdirs("/var/mobile/Library", 501, 0755);
    mkdirs("/var/root", 0, 0700);
    mkdirs("/usr/bin", 0, 0755);
    putFile("/etc/passwd", 0, 0644, "root:0\nmobile:501\n");
    putFile("/var/mobile/Documents/readme.txt", 501, 0644, "Файл в виртуальной ФС песочницы.\n");
    resetProcs();
}

// ---- снапшот ----
std::string hex(const std::string& s) {
    static const char* h = "0123456789abcdef"; std::string o;
    for (unsigned char c : s) { o += h[c >> 4]; o += h[c & 15]; }
    return o;
}
std::string unhex(const std::string& s) {
    std::string o; auto v = [](char c) { return c >= '0' && c <= '9' ? c - '0' : c >= 'a' && c <= 'f' ? c - 'a' + 10 : 0; };
    for (size_t i = 0; i + 1 < s.size(); i += 2) o += (char)(v(s[i]) * 16 + v(s[i + 1]));
    return o;
}
void ser(const NP& n, const std::string& path, std::string& out) {
    for (auto& kv : n->kids) {
        std::string p = path == "/" ? "/" + kv.first : path + "/" + kv.first;
        out += "N|" + p + "|" + (kv.second->dir ? "1" : "0") + "|" + std::to_string(kv.second->uid) + "|" +
               std::to_string(kv.second->mode) + "|" + hex(kv.second->data) + "\n";
        if (kv.second->dir) ser(kv.second, p, out);
    }
}
std::string snapshot() {
    std::string out = "V|" + std::to_string(K.version) + "|" + (K.jb ? "1" : "0") + "|" +
                      std::to_string(K.uid) + "|" + K.cwd + "\n";
    ser(K.root, "/", out);
    return out;
}
bool restore(const std::string& s) {
    std::istringstream is(s); std::string line;
    if (!std::getline(is, line)) return false;
    auto h = splitKeep(line, '|');
    if (h.size() != 5 || h[0] != "V") return false;
    int ver = atoi(h[1].c_str());
    if (ver != 16 && ver != 26) return false;
    boot(ver);
    K.root = mk(true, 0, 0755);
    K.jb = h[2] == "1"; K.uid = atoi(h[3].c_str()) == 0 ? 0 : 501;
    while (std::getline(is, line)) {
        auto t = splitKeep(line, '|');
        if (t.size() != 6 || t[0] != "N") continue;
        NP p; std::string name, pabs;
        if (!parentOf(t[1], p, name, pabs)) continue;
        p->kids[name] = mk(t[2] == "1", atoi(t[3].c_str()), atoi(t[4].c_str()) & 07777, unhex(t[5]));
    }
    if (!lookup("/System")) { boot(ver); return false; }
    NP c = lookup(h[4]);
    K.cwd = (c && c->dir) ? h[4] : "/var/mobile";
    resetProcs();
    return true;
}

// ---- команды ----
std::string cmdLs(const std::string& arg) {
    std::string abs = normalize(arg.empty() ? "." : arg);
    NP n = lookup(abs);
    if (!n) return "ls: " + abs + ": нет такого файла\n";
    if (!n->dir) return abs + "\n";
    std::string out;
    for (auto& kv : n->kids) {
        char buf[32]; snprintf(buf, sizeof buf, "%c %4d %04o ", kv.second->dir ? 'd' : '-', kv.second->uid, kv.second->mode);
        out += buf + kv.first + "\n";
    }
    return out.empty() ? "(пусто)\n" : out;
}

std::string writeFile(const std::string& path, const std::string& text, bool append) {
    std::string abs = normalize(path);
    NP f = lookup(abs);
    if (f) {
        if (f->dir) return "echo: это каталог\n";
        if (!canWrite(f, abs)) return "echo: " + abs + ": Permission denied\n";
        f->data = append ? f->data + text + "\n" : text + "\n";
        return "";
    }
    NP p; std::string name, pabs;
    if (!parentOf(abs, p, name, pabs)) return "echo: неверный путь\n";
    if (!canWrite(p, pabs)) return "echo: " + abs + ": Permission denied\n";
    p->kids[name] = mk(false, K.uid, 0644, text + "\n");
    return "";
}

std::string jailbreak() {
    if (K.version != 16)
        return "jailbreak: недоступно в профиле iOS 26 (в модели включены жёсткие политики; повышение запрещено)\n";
    if (K.jb) return "jailbreak: уже выполнен. Используйте 'su' или 'sudo'.\n";
    K.jb = true;
    mkdirs("/var/jb/usr/bin", 0, 0755);
    mkdirs("/var/jb/etc", 0, 0755);
    mkdirs("/var/jb/Applications", 0, 0755);
    mkdirs("/Applications/Cydia.app", 0, 0755);
    putFile("/var/jb/.installed_jb", 0, 0644, "rootless layout, virtual only\n");
    resetProcs();
    return "[1/5] поиск уязвимости в модели ядра... ok\n"
           "[2/5] снятие sandbox-профиля (в модели)... ok\n"
           "[3/5] remount / как rw (в модели)... ok\n"
           "[4/5] rootless-раскладка /var/jb, Cydia.app... ok\n"
           "[5/5] запуск jbd (pid 300)... ok\n"
           "Готово. 'su' или 'sudo <команда>' дают root только внутри песочницы.\n";
}

std::string exec1(const std::string& line);

std::string cmdChmod(const std::vector<std::string>& t) {
    if (t.size() < 3) return "usage: chmod <восьмеричный режим> <путь>\n";
    char* end = nullptr; long mode = strtol(t[1].c_str(), &end, 8);
    if (*end != '\0' || mode < 0 || mode > 07777) return "chmod: неверный режим\n";
    std::string abs = normalize(t[2]); NP n = lookup(abs);
    if (!n) return "chmod: нет такого файла\n";
    bool ok = K.uid == 0 ? rootAllowed(abs) : n->uid == K.uid;
    if (!ok) return "chmod: " + abs + ": Operation not permitted\n";
    n->mode = (int)mode; return "";
}

std::string cmdKill(const std::vector<std::string>& t) {
    if (t.size() < 2) return "usage: kill <pid>\n";
    char* end = nullptr; long pid = strtol(t[1].c_str(), &end, 10);
    if (*end != '\0') return "kill: неверный pid\n";
    for (size_t i = 0; i < K.procs.size(); i++) if (K.procs[i].pid == pid) {
        if (pid == 1) return "kill: launchd: Operation not permitted\n";
        if (K.uid != 0 && K.procs[i].uid != K.uid) return "kill: Operation not permitted\n";
        K.procs.erase(K.procs.begin() + i); return "";
    }
    return "kill: нет такого процесса\n";
}

std::string exec1(const std::string& l) {
    size_t gt = l.find(" >> "); bool app = gt != std::string::npos;
    if (!app) gt = l.find(" > ");
    auto tok = split(l, ' ');
    if (tok.empty()) return "";
    const std::string& c = tok[0];
    std::string a1 = tok.size() > 1 ? tok[1] : "";

    if (c == "help") return "help ls cat cd pwd mkdir rm touch echo id whoami uname sw_vers chmod ps kill su sudo exit jailbreak jbctl apt reboot\n";
    if (c == "pwd") return K.cwd + "\n";
    if (c == "id") return K.uid == 0 ? "uid=0(root)\n" : "uid=501(mobile)\n";
    if (c == "whoami") return K.uid == 0 ? "root\n" : "mobile\n";
    if (c == "uname") return K.version == 26 ? "Darwin sandbox 25.0.0 (simulated)\n" : "Darwin sandbox 22.6.0 (simulated)\n";
    if (c == "sw_vers") { NP f = lookup("/System/Library/CoreServices/SystemVersion.plist"); return f ? f->data : ""; }
    if (c == "ls") return cmdLs(a1);
    if (c == "chmod") return cmdChmod(tok);
    if (c == "kill") return cmdKill(tok);
    if (c == "ps") {
        std::string o = "PID  UID  NAME\n";
        for (auto& p : K.procs) { char b[64]; snprintf(b, sizeof b, "%-4d %-4d ", p.pid, p.uid); o += b + p.name + "\n"; }
        return o;
    }
    if (c == "cd") {
        std::string abs = normalize(a1.empty() ? "/var/mobile" : a1); NP n = lookup(abs);
        if (!n || !n->dir) return "cd: " + abs + ": не каталог\n";
        K.cwd = abs; return "";
    }
    if (c == "cat") {
        NP n = lookup(normalize(a1));
        if (!n || n->dir) return "cat: нет такого файла\n";
        return n->data;
    }
    if (c == "echo") {
        if (gt == std::string::npos) { std::string t = l.substr(4); return (t.empty() ? t : t.substr(1)) + "\n"; }
        std::string text = l.substr(5 <= l.size() ? 5 : l.size());
        text = text.substr(0, gt - 5 > text.size() ? text.size() : gt - 5);
        std::string path = l.substr(gt + (app ? 4 : 3));
        return writeFile(path, text, app);
    }
    if (c == "mkdir" || c == "touch") {
        std::string abs = normalize(a1); NP p; std::string name, pabs;
        if (a1.empty() || !parentOf(abs, p, name, pabs)) return c + ": неверный путь\n";
        if (!canWrite(p, pabs)) return c + ": " + abs + ": Permission denied\n";
        if (!p->kids.count(name)) p->kids[name] = mk(c == "mkdir", K.uid, c == "mkdir" ? 0755 : 0644);
        return "";
    }
    if (c == "rm") {
        std::string abs = normalize(a1); NP p; std::string name, pabs;
        if (abs == "/" || !parentOf(abs, p, name, pabs) || !p->kids.count(name)) return "rm: нет такого файла\n";
        if (!canWrite(p, pabs)) return "rm: " + abs + ": Permission denied\n";
        p->kids.erase(name); return "";
    }
    if (c == "jailbreak") return jailbreak();
    if (c == "jbctl") {
        return std::string("jailbroken: ") + (K.jb ? "yes" : "no") + "\nprofile: iOS " + std::to_string(K.version) +
               "\nbackend: in-memory VFS\nhost syscalls: 0\n";
    }
    if (c == "su") {
        if (!K.jb) return "su: Permission denied\n";
        K.uid = 0; K.cwd = "/var/root"; return "";
    }
    if (c == "sudo") {
        if (!K.jb) return "sudo: Permission denied\n";
        if (tok.size() < 2 || tok[1] == "sudo") return "usage: sudo <команда>\n";
        int saved = K.uid; K.uid = 0;
        std::string r = exec1(l.substr(l.find("sudo") + 5));
        K.uid = saved; return r;
    }
    if (c == "exit") { K.uid = 501; K.cwd = "/var/mobile"; return ""; }
    if (c == "apt") {
        if (a1 != "install" || tok.size() < 3) return "usage: apt install <пакет>\n";
        const std::string& pkg = tok[2];
        if (!K.jb || K.uid != 0) return "apt: нужен jailbreak и root (su)\n";
        if (!std::all_of(pkg.begin(), pkg.end(), [](char ch) { return isalnum((unsigned char)ch) || ch == '-' || ch == '_'; }))
            return "apt: недопустимое имя пакета\n";
        putFile("/var/jb/usr/bin/" + pkg, 0, 0755, "#!virtual\n");
        return "Установлен " + pkg + " -> /var/jb/usr/bin/" + pkg + "\n";
    }
    if (c == "reboot") { int v = K.version; boot(v); return "Перезагрузка... jailbreak сброшен (semi-untethered модель).\n"; }
    return c + ": команда не найдена\n";
}

std::string run(const std::string& line) {
    std::lock_guard<std::mutex> g(K.m);
    return exec1(line);
}
} // namespace

extern "C" {
JNIEXPORT void JNICALL Java_com_example_mtkrender_VKernel_boot(JNIEnv*, jobject, jint version) {
    std::lock_guard<std::mutex> g(K.m); boot(version);
}
JNIEXPORT jstring JNICALL Java_com_example_mtkrender_VKernel_exec(JNIEnv* env, jobject, jstring line) {
    const char* s = env->GetStringUTFChars(line, nullptr);
    std::string out = run(s ? s : "");
    if (s) env->ReleaseStringUTFChars(line, s);
    return env->NewStringUTF(out.c_str());
}
JNIEXPORT jstring JNICALL Java_com_example_mtkrender_VKernel_prompt(JNIEnv* env, jobject) {
    std::lock_guard<std::mutex> g(K.m);
    std::string p = std::string(K.uid == 0 ? "root" : "mobile") + "@ios" + std::to_string(K.version) + ":" + K.cwd + (K.uid == 0 ? "# " : "$ ");
    return env->NewStringUTF(p.c_str());
}
JNIEXPORT jstring JNICALL Java_com_example_mtkrender_VKernel_snapshot(JNIEnv* env, jobject) {
    std::lock_guard<std::mutex> g(K.m);
    return env->NewStringUTF(snapshot().c_str());
}
JNIEXPORT jboolean JNICALL Java_com_example_mtkrender_VKernel_restore(JNIEnv* env, jobject, jstring data) {
    const char* s = env->GetStringUTFChars(data, nullptr);
    std::string in = s ? s : "";
    if (s) env->ReleaseStringUTFChars(data, s);
    std::lock_guard<std::mutex> g(K.m);
    return restore(in) ? JNI_TRUE : JNI_FALSE;
}
}
